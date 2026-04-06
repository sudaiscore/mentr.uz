package uz.mentr.api.payment;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.access.AccessScopeService;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.group.Group;
import uz.mentr.api.group.GroupRepository;
import uz.mentr.api.group.GroupStatus;
import uz.mentr.api.group.GroupStudent;
import uz.mentr.api.group.GroupStudentRepository;
import uz.mentr.api.payment.dto.*;
import uz.mentr.api.student.StudentRepository;
import uz.mentr.api.student.StudentStatus;
import uz.mentr.api.teacher.TeacherServiceImpl;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

    private static final Set<PaymentStatus> OPEN_STATUSES = Set.of(PaymentStatus.unpaid, PaymentStatus.partial);
    private static final Sort DEFAULT_SORT = Sort.by(
            Sort.Order.desc("billingMonth"),
            Sort.Order.asc("dueDate"),
            Sort.Order.desc("updatedAt")
    );

    private final PaymentRepository paymentRepository;
    private final PaymentTransactionRepository paymentTransactionRepository;
    private final GroupStudentRepository groupStudentRepository;
    private final GroupRepository groupRepository;
    private final StudentRepository studentRepository;
    private final TeacherServiceImpl teacherService;
    private final AccessScopeService accessScopeService;

    @Override
    @Transactional
    public PaymentPageResponse list(
            AuthenticatedPrincipal principal,
            LocalDate month,
            UUID groupId,
            UUID studentId,
            PaymentStatus status,
            int page,
            int size
    ) {
        size = Math.min(Math.max(size, 1), 100);
        LocalDate normalizedMonth = month != null ? normalizeMonth(month) : null;
        PageRequest pageable = PageRequest.of(page, size, DEFAULT_SORT);

        return switch (principal.role()) {
            case TEACHER -> listForTeacher(principal.userId(), normalizedMonth, groupId, studentId, status, pageable);
            case PARENT -> listForParent(principal.userId(), normalizedMonth, groupId, studentId, status, pageable);
            case STUDENT -> listForStudent(principal.userId(), normalizedMonth, groupId, studentId, status, pageable);
            default -> throw ApiException.forbidden("Access denied");
        };
    }

    @Override
    @Transactional
    public PaymentDetailResponse get(AuthenticatedPrincipal principal, UUID paymentId) {
        Payment payment = switch (principal.role()) {
            case TEACHER -> {
                TeacherProfile teacher = teacherService.resolveTeacher(principal.userId());
                yield paymentRepository.findByIdAndTeacher_Id(paymentId, teacher.getId())
                        .orElseThrow(() -> ApiException.notFound("Payment not found"));
            }
            case PARENT -> {
                Set<UUID> childIds = accessScopeService.listLinkedChildIds(principal.userId());
                if (childIds.isEmpty()) {
                    throw ApiException.notFound("Payment not found");
                }
                yield paymentRepository.findByIdAndStudent_IdIn(paymentId, childIds)
                        .orElseThrow(() -> ApiException.notFound("Payment not found"));
            }
            case STUDENT -> {
                StudentProfile self = accessScopeService.resolveStudentSelf(principal.userId());
                yield paymentRepository.findByIdAndStudent_Id(paymentId, self.getId())
                        .orElseThrow(() -> ApiException.notFound("Payment not found"));
            }
            default -> throw ApiException.forbidden("Access denied");
        };

        if (applyDerivedStatus(payment, LocalDate.now())) {
            payment = paymentRepository.save(payment);
        }

        return toDetail(payment);
    }

    @Override
    @Transactional
    public GenerateMonthlyPaymentsResponse generate(UUID userId, GenerateMonthlyPaymentsRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        LocalDate billingMonth = normalizeMonth(request.getBillingMonth());

        int created = 0;
        int skipped = 0;

        for (GroupStudent membership : groupStudentRepository.findAllActiveMembershipsByTeacherId(teacher.getId())) {
            StudentProfile student = membership.getStudent();
            Group group = membership.getGroup();

            if (student == null || group == null) {
                skipped++;
                continue;
            }
            if (student.getStatus() != StudentStatus.ACTIVE || group.getStatus() != GroupStatus.ACTIVE) {
                skipped++;
                continue;
            }
            if (paymentRepository.findByStudent_IdAndBillingMonth(student.getId(), billingMonth).isPresent()) {
                skipped++;
                continue;
            }

            BigDecimal expectedAmount = deriveExpectedAmount(membership);
            Payment payment = new Payment();
            payment.setTeacher(teacher);
            payment.setStudent(student);
            payment.setGroup(group);
            payment.setBillingMonth(billingMonth);
            payment.setExpectedAmount(expectedAmount);
            payment.setPaidAmount(money(BigDecimal.ZERO));
            payment.setOutstandingAmount(expectedAmount);
            payment.setDueDate(deriveDueDate(group, billingMonth));
            applyDerivedStatus(payment, LocalDate.now());
            paymentRepository.save(payment);
            created++;
        }

        return GenerateMonthlyPaymentsResponse.builder()
                .billingMonth(billingMonth)
                .created(created)
                .skipped(skipped)
                .build();
    }

    @Override
    @Transactional
    public PaymentDetailResponse addManualTransaction(UUID userId, UUID paymentId, CreateManualPaymentRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        Payment payment = paymentRepository.findByIdAndTeacher_Id(paymentId, teacher.getId())
                .orElseThrow(() -> ApiException.notFound("Payment not found"));

        if (payment.getStatus() == PaymentStatus.cancelled) {
            throw ApiException.badRequest("Cancelled payments cannot accept transactions");
        }

        applyDerivedStatus(payment, LocalDate.now());

        BigDecimal amount = money(request.getAmount());
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.badRequest("Amount must be greater than 0");
        }
        if (amount.compareTo(payment.getOutstandingAmount()) > 0) {
            throw ApiException.badRequest("Amount cannot exceed the outstanding balance");
        }

        String transactionReference = blankToNull(request.getTransactionReference());
        if (transactionReference != null && paymentTransactionRepository.existsByTransactionReference(transactionReference)) {
            throw ApiException.conflict("Transaction reference already exists");
        }

        PaymentTransaction transaction = new PaymentTransaction();
        transaction.setTeacher(teacher);
        transaction.setPayment(payment);
        transaction.setStudent(payment.getStudent());
        transaction.setAmount(amount);
        transaction.setMethod(request.getMethod());
        transaction.setTransactionReference(transactionReference);
        transaction.setNotes(blankToNull(request.getNotes()));
        transaction.setReceivedByUserId(userId);
        transaction.setPaidAt(Instant.now());
        paymentTransactionRepository.save(transaction);

        payment.setPaidAmount(money(payment.getPaidAmount().add(amount)));
        applyDerivedStatus(payment, LocalDate.now());
        paymentRepository.save(payment);

        return toDetail(payment);
    }

    @Override
    @Transactional
    public PaymentDetailResponse cancel(UUID userId, UUID paymentId) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        Payment payment = paymentRepository.findByIdAndTeacher_Id(paymentId, teacher.getId())
                .orElseThrow(() -> ApiException.notFound("Payment not found"));

        if (payment.getStatus() == PaymentStatus.cancelled) {
            return toDetail(payment);
        }
        if (paymentTransactionRepository.existsByPayment_Id(paymentId)) {
            throw ApiException.badRequest("Only payments without transactions can be cancelled");
        }

        payment.setPaidAmount(money(BigDecimal.ZERO));
        payment.setOutstandingAmount(money(BigDecimal.ZERO));
        payment.setStatus(PaymentStatus.cancelled);
        payment = paymentRepository.save(payment);
        return toDetail(payment);
    }

    private PaymentPageResponse listForTeacher(
            UUID userId,
            LocalDate month,
            UUID groupId,
            UUID studentId,
            PaymentStatus status,
            PageRequest pageable
    ) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        paymentRepository.markOverdueForTeacher(teacher.getId(), LocalDate.now(), OPEN_STATUSES, PaymentStatus.overdue);

        if (groupId != null) {
            groupRepository.findByIdAndTeacherId(groupId, teacher.getId())
                    .orElseThrow(() -> ApiException.notFound("Group not found"));
        }
        Set<UUID> studentIds = null;
        if (studentId != null) {
            studentRepository.findByIdAndTeacherId(studentId, teacher.getId())
                    .orElseThrow(() -> ApiException.notFound("Student not found"));
            studentIds = Set.of(studentId);
        }

        Page<Payment> paymentPage = paymentRepository.findAll(
                PaymentRepository.filterBy(teacher.getId(), studentIds, groupId, month, status),
                pageable
        );
        return toPageResponse(paymentPage, pageable.getPageNumber(), pageable.getPageSize());
    }

    private PaymentPageResponse listForParent(
            UUID userId,
            LocalDate month,
            UUID groupId,
            UUID studentId,
            PaymentStatus status,
            PageRequest pageable
    ) {
        if (groupId != null) {
            throw ApiException.badRequest("groupId filter is only available to teachers");
        }

        Set<UUID> childIds = accessScopeService.listLinkedChildIds(userId);
        if (childIds.isEmpty()) {
            return emptyPage(pageable.getPageNumber(), pageable.getPageSize());
        }
        Set<UUID> scopedIds = childIds;
        if (studentId != null) {
            if (!childIds.contains(studentId)) {
                throw ApiException.notFound("Student not found");
            }
            scopedIds = Set.of(studentId);
        }

        paymentRepository.markOverdueForStudents(scopedIds, LocalDate.now(), OPEN_STATUSES, PaymentStatus.overdue);
        Page<Payment> paymentPage = paymentRepository.findAll(
                PaymentRepository.filterBy(null, scopedIds, null, month, status),
                pageable
        );
        return toPageResponse(paymentPage, pageable.getPageNumber(), pageable.getPageSize());
    }

    private PaymentPageResponse listForStudent(
            UUID userId,
            LocalDate month,
            UUID groupId,
            UUID studentId,
            PaymentStatus status,
            PageRequest pageable
    ) {
        if (groupId != null) {
            throw ApiException.badRequest("groupId filter is only available to teachers");
        }

        StudentProfile self = accessScopeService.resolveStudentSelf(userId);
        if (studentId != null && !self.getId().equals(studentId)) {
            throw ApiException.notFound("Student not found");
        }

        Set<UUID> scopedIds = Set.of(self.getId());
        paymentRepository.markOverdueForStudents(scopedIds, LocalDate.now(), OPEN_STATUSES, PaymentStatus.overdue);
        Page<Payment> paymentPage = paymentRepository.findAll(
                PaymentRepository.filterBy(null, scopedIds, null, month, status),
                pageable
        );
        return toPageResponse(paymentPage, pageable.getPageNumber(), pageable.getPageSize());
    }

    private PaymentPageResponse toPageResponse(Page<Payment> paymentPage, int page, int size) {
        return PaymentPageResponse.builder()
                .content(paymentPage.getContent().stream().map(this::toListItem).toList())
                .page(page)
                .size(size)
                .totalElements(paymentPage.getTotalElements())
                .totalPages(paymentPage.getTotalPages())
                .last(paymentPage.isLast())
                .build();
    }

    private PaymentPageResponse emptyPage(int page, int size) {
        return PaymentPageResponse.builder()
                .content(List.of())
                .page(page)
                .size(size)
                .totalElements(0)
                .totalPages(0)
                .last(true)
                .build();
    }

    private PaymentListItemResponse toListItem(Payment payment) {
        return PaymentListItemResponse.builder()
                .id(payment.getId().toString())
                .studentId(payment.getStudent().getId().toString())
                .studentFullName(payment.getStudent().getFullName())
                .studentPhone(payment.getStudent().getPhone())
                .groupId(payment.getGroup() != null ? payment.getGroup().getId().toString() : null)
                .groupName(payment.getGroup() != null ? payment.getGroup().getName() : null)
                .billingMonth(payment.getBillingMonth())
                .expectedAmount(payment.getExpectedAmount())
                .paidAmount(payment.getPaidAmount())
                .outstandingAmount(payment.getOutstandingAmount())
                .dueDate(payment.getDueDate())
                .status(payment.getStatus().name())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }

    private PaymentDetailResponse toDetail(Payment payment) {
        List<PaymentTransactionResponse> transactions = paymentTransactionRepository
                .findAllByPayment_IdOrderByPaidAtDesc(payment.getId())
                .stream()
                .map(this::toTransactionResponse)
                .toList();

        return PaymentDetailResponse.builder()
                .id(payment.getId().toString())
                .studentId(payment.getStudent().getId().toString())
                .studentFullName(payment.getStudent().getFullName())
                .studentPhone(payment.getStudent().getPhone())
                .groupId(payment.getGroup() != null ? payment.getGroup().getId().toString() : null)
                .groupName(payment.getGroup() != null ? payment.getGroup().getName() : null)
                .billingMonth(payment.getBillingMonth())
                .expectedAmount(payment.getExpectedAmount())
                .paidAmount(payment.getPaidAmount())
                .outstandingAmount(payment.getOutstandingAmount())
                .dueDate(payment.getDueDate())
                .status(payment.getStatus().name())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .transactions(transactions)
                .build();
    }

    private PaymentTransactionResponse toTransactionResponse(PaymentTransaction transaction) {
        return PaymentTransactionResponse.builder()
                .id(transaction.getId().toString())
                .amount(transaction.getAmount())
                .method(transaction.getMethod().name())
                .transactionReference(transaction.getTransactionReference())
                .notes(transaction.getNotes())
                .paidByUserId(transaction.getPaidByUserId() != null ? transaction.getPaidByUserId().toString() : null)
                .receivedByUserId(transaction.getReceivedByUserId() != null ? transaction.getReceivedByUserId().toString() : null)
                .paidAt(transaction.getPaidAt())
                .createdAt(transaction.getCreatedAt())
                .build();
    }

    private LocalDate normalizeMonth(LocalDate month) {
        LocalDate value = month != null ? month : LocalDate.now();
        return value.withDayOfMonth(1);
    }

    private BigDecimal deriveExpectedAmount(GroupStudent membership) {
        BigDecimal amount = membership.getCustomMonthlyFee() != null
                ? membership.getCustomMonthlyFee()
                : membership.getGroup().getMonthlyFee();
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.badRequest("Monthly fee must be positive for payment generation");
        }
        return money(amount);
    }

    private LocalDate deriveDueDate(Group group, LocalDate billingMonth) {
        YearMonth yearMonth = YearMonth.from(billingMonth);
        return switch (group.getPaymentDueType()) {
            case BEGINNING_OF_MONTH -> yearMonth.atDay(1);
            case END_OF_MONTH -> yearMonth.atEndOfMonth();
        };
    }

    private boolean applyDerivedStatus(Payment payment, LocalDate today) {
        BigDecimal expected = money(payment.getExpectedAmount());
        BigDecimal paid = money(payment.getPaidAmount() != null ? payment.getPaidAmount() : BigDecimal.ZERO);
        BigDecimal outstanding = payment.getStatus() == PaymentStatus.cancelled
                ? money(BigDecimal.ZERO)
                : money(expected.subtract(paid));

        if (outstanding.compareTo(BigDecimal.ZERO) < 0) {
            throw ApiException.badRequest("Overpayment is not allowed");
        }

        PaymentStatus nextStatus;
        if (payment.getStatus() == PaymentStatus.cancelled) {
            nextStatus = PaymentStatus.cancelled;
        } else if (paid.compareTo(BigDecimal.ZERO) == 0) {
            nextStatus = PaymentStatus.unpaid;
        } else if (paid.compareTo(expected) < 0) {
            nextStatus = PaymentStatus.partial;
        } else {
            nextStatus = PaymentStatus.paid;
        }

        if (nextStatus != PaymentStatus.cancelled
                && outstanding.compareTo(BigDecimal.ZERO) > 0
                && payment.getDueDate() != null
                && payment.getDueDate().isBefore(today)) {
            nextStatus = PaymentStatus.overdue;
        }

        boolean changed = paid.compareTo(payment.getPaidAmount() != null ? payment.getPaidAmount() : BigDecimal.ZERO) != 0
                || outstanding.compareTo(payment.getOutstandingAmount() != null ? payment.getOutstandingAmount() : BigDecimal.ZERO) != 0
                || nextStatus != payment.getStatus();

        payment.setExpectedAmount(expected);
        payment.setPaidAmount(paid);
        payment.setOutstandingAmount(outstanding);
        payment.setStatus(nextStatus);
        return changed;
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}



