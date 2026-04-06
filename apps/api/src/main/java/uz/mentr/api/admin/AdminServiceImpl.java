package uz.mentr.api.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.admin.dto.AdminAuditLogItemResponse;
import uz.mentr.api.admin.dto.AdminDashboardResponse;
import uz.mentr.api.admin.dto.AdminTeacherDetailResponse;
import uz.mentr.api.admin.dto.AdminTeacherListItemResponse;
import uz.mentr.api.admin.dto.AdminTeacherPageResponse;
import uz.mentr.api.admin.dto.CreateAdminTeacherRequest;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.group.GroupRepository;
import uz.mentr.api.student.StudentRepository;
import uz.mentr.api.user.User;
import uz.mentr.api.user.UserRepository;
import uz.mentr.api.user.UserRole;
import uz.mentr.api.user.profile.ParentProfileRepository;
import uz.mentr.api.user.profile.TeacherProfile;
import uz.mentr.api.user.profile.TeacherProfileRepository;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private static final String TARGET_TYPE_TEACHER = "TEACHER";
    private static final String ACTION_TEACHER_CREATED = "TEACHER_CREATED";
    private static final String ACTION_TEACHER_ACTIVATED = "TEACHER_ACTIVATED";
    private static final String ACTION_TEACHER_SUSPENDED = "TEACHER_SUSPENDED";

    private final TeacherProfileRepository teacherProfileRepository;
    private final StudentRepository studentRepository;
    private final ParentProfileRepository parentProfileRepository;
    private final GroupRepository groupRepository;
    private final UserRepository userRepository;
    private final AdminAuditLogRepository adminAuditLogRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardResponse getDashboard() {
        return AdminDashboardResponse.builder()
                .totalTeachers(teacherProfileRepository.count())
                .totalStudents(studentRepository.count())
                .totalParents(parentProfileRepository.count())
                .totalGroups(groupRepository.count())
                .activeTeachers(teacherProfileRepository.countActiveTeachers())
                .suspendedTeachers(teacherProfileRepository.countSuspendedTeachers())
                .recentActions(adminAuditLogRepository.findTop10ByOrderByCreatedAtDesc().stream()
                        .map(this::toAuditItem)
                        .toList())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AdminTeacherPageResponse listTeachers(String search, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        Page<TeacherProfile> teacherPage = hasText(search)
                ? teacherProfileRepository.searchForAdmin(search.trim(), PageRequest.of(safePage, safeSize))
                : teacherProfileRepository.findAllByOrderByFullNameAsc(PageRequest.of(safePage, safeSize));

        return AdminTeacherPageResponse.builder()
                .content(teacherPage.getContent().stream().map(this::toTeacherListItem).toList())
                .page(safePage)
                .size(safeSize)
                .totalElements(teacherPage.getTotalElements())
                .totalPages(teacherPage.getTotalPages())
                .last(teacherPage.isLast())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AdminTeacherDetailResponse getTeacher(UUID teacherId) {
        return toTeacherDetail(findTeacher(teacherId));
    }

    @Override
    @Transactional
    public AdminTeacherDetailResponse createTeacher(UUID adminUserId, CreateAdminTeacherRequest request) {
        User adminUser = findSuperAdmin(adminUserId);
        String phone = request.getPhone().trim();
        if (userRepository.existsByPhone(phone)) {
            throw ApiException.badRequest("Phone is already registered");
        }

        User user = new User();
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setRole(UserRole.TEACHER);
        user.setActive(true);
        User savedUser = userRepository.save(user);

        TeacherProfile teacher = new TeacherProfile();
        teacher.setUser(savedUser);
        teacher.setFullName(request.getFullName().trim());
        teacher.setBrandName(blankToNull(request.getBrandName()));
        TeacherProfile savedTeacher = teacherProfileRepository.save(teacher);

        logAction(adminUser, ACTION_TEACHER_CREATED, savedTeacher.getId(),
                "Created teacher account for " + savedTeacher.getFullName());

        return toTeacherDetail(savedTeacher);
    }

    @Override
    @Transactional
    public AdminTeacherDetailResponse activateTeacher(UUID adminUserId, UUID teacherId) {
        User adminUser = findSuperAdmin(adminUserId);
        TeacherProfile teacher = findTeacher(teacherId);
        teacher.getUser().setActive(true);
        userRepository.save(teacher.getUser());

        logAction(adminUser, ACTION_TEACHER_ACTIVATED, teacher.getId(),
                teacher.getFullName() + " account activated");

        return toTeacherDetail(teacher);
    }

    @Override
    @Transactional
    public AdminTeacherDetailResponse suspendTeacher(UUID adminUserId, UUID teacherId) {
        User adminUser = findSuperAdmin(adminUserId);
        TeacherProfile teacher = findTeacher(teacherId);
        teacher.getUser().setActive(false);
        userRepository.save(teacher.getUser());

        logAction(adminUser, ACTION_TEACHER_SUSPENDED, teacher.getId(),
                teacher.getFullName() + " account suspended");

        return toTeacherDetail(teacher);
    }

    private TeacherProfile findTeacher(UUID teacherId) {
        return teacherProfileRepository.findAdminDetailById(teacherId)
                .orElseThrow(() -> ApiException.notFound("Teacher not found"));
    }

    private User findSuperAdmin(UUID adminUserId) {
        User adminUser = userRepository.findById(adminUserId)
                .orElseThrow(() -> ApiException.notFound("Admin user not found"));
        if (adminUser.getRole() != UserRole.SUPER_ADMIN) {
            throw ApiException.forbidden("Access denied");
        }
        return adminUser;
    }

    private void logAction(User adminUser, String action, UUID targetId, String description) {
        AdminAuditLog log = new AdminAuditLog();
        log.setAdminUser(adminUser);
        log.setAction(action);
        log.setTargetType(TARGET_TYPE_TEACHER);
        log.setTargetId(targetId);
        log.setDescription(description);
        adminAuditLogRepository.save(log);
    }

    private AdminTeacherListItemResponse toTeacherListItem(TeacherProfile teacher) {
        boolean active = teacher.getUser().isActive();
        return AdminTeacherListItemResponse.builder()
                .id(teacher.getId().toString())
                .userId(teacher.getUser().getId().toString())
                .fullName(teacher.getFullName())
                .brandName(teacher.getBrandName())
                .phone(teacher.getUser().getPhone())
                .active(active)
                .status(active ? "ACTIVE" : "SUSPENDED")
                .accessSummary(active ? "Active access" : "Suspended access")
                .studentsCount(studentRepository.countByTeacherId(teacher.getId()))
                .groupsCount(groupRepository.countByTeacherId(teacher.getId()))
                .createdAt(teacher.getCreatedAt())
                .build();
    }

    private AdminTeacherDetailResponse toTeacherDetail(TeacherProfile teacher) {
        boolean active = teacher.getUser().isActive();
        return AdminTeacherDetailResponse.builder()
                .id(teacher.getId().toString())
                .userId(teacher.getUser().getId().toString())
                .fullName(teacher.getFullName())
                .brandName(teacher.getBrandName())
                .phone(teacher.getUser().getPhone())
                .active(active)
                .status(active ? "ACTIVE" : "SUSPENDED")
                .accessSummary(active ? "Active access" : "Suspended access")
                .studentsCount(studentRepository.countByTeacherId(teacher.getId()))
                .groupsCount(groupRepository.countByTeacherId(teacher.getId()))
                .createdAt(teacher.getCreatedAt())
                .updatedAt(teacher.getUser().getUpdatedAt() != null ? teacher.getUser().getUpdatedAt() : teacher.getUpdatedAt())
                .recentAuditActions(adminAuditLogRepository
                        .findTop10ByTargetTypeAndTargetIdOrderByCreatedAtDesc(TARGET_TYPE_TEACHER, teacher.getId())
                        .stream()
                        .map(this::toAuditItem)
                        .toList())
                .build();
    }

    private AdminAuditLogItemResponse toAuditItem(AdminAuditLog log) {
        return AdminAuditLogItemResponse.builder()
                .id(log.getId().toString())
                .action(log.getAction())
                .targetType(log.getTargetType())
                .targetId(log.getTargetId() != null ? log.getTargetId().toString() : null)
                .description(log.getDescription())
                .adminPhone(log.getAdminUser().getPhone())
                .createdAt(log.getCreatedAt())
                .build();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private String blankToNull(String value) {
        return hasText(value) ? value.trim() : null;
    }
}

