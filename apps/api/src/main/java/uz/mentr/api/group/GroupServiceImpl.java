package uz.mentr.api.group;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.group.dto.*;
import uz.mentr.api.student.StudentRepository;
import uz.mentr.api.teacher.TeacherServiceImpl;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;

/**
 * Tenant-scoped group service.
 *
 * <h3>Tenant isolation pattern (every method):</h3>
 * <pre>
 *   userId (JWT) → resolveTeacher() → TeacherProfile (tenant ID)
 *                                    → all queries scoped to teacher.id
 * </pre>
 *
 * <h3>Active-group constraint enforcement:</h3>
 * <p>When adding a student, {@code findActiveByStudentId} checks for any
 * existing ACTIVE membership within this teacher's tenant. If found → 409 Conflict.
 * The DB partial unique index is the safety net if this check is bypassed.</p>
 *
 * <h3>Schedule replacement (PATCH):</h3>
 * <p>If {@code UpdateGroupRequest.schedules} is non-null, all existing schedule
 * rows for the group are deleted and the new list is inserted atomically within
 * the same transaction. Pass null to skip.</p>
 */
@Service
@RequiredArgsConstructor
public class GroupServiceImpl implements GroupService {

    private final GroupRepository groupRepository;
    private final GroupScheduleRepository scheduleRepository;
    private final GroupStudentRepository groupStudentRepository;
    private final StudentRepository studentRepository;
    private final TeacherServiceImpl teacherService;

    // ─── List ─────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public GroupPageResponse list(UUID userId, String search, GroupStatus status, int page, int size) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        size = Math.min(size, 100);
        String normalizedSearch = blankToNull(search);
        PageRequest pageRequest = PageRequest.of(page, size);

        Page<Group> groupPage;
        if (normalizedSearch == null && status == null) {
            groupPage = groupRepository.findByTeacherIdOrderByNameAsc(
                    teacher.getId(),
                    pageRequest
            );
        } else if (normalizedSearch == null) {
            groupPage = groupRepository.findByTeacherIdAndStatusOrderByNameAsc(
                    teacher.getId(),
                    status,
                    pageRequest
            );
        } else if (status == null) {
            groupPage = groupRepository.searchByTeacherAndSearch(
                    teacher.getId(),
                    normalizedSearch,
                    pageRequest
            );
        } else {
            groupPage = groupRepository.searchByTeacherAndStatusAndSearch(
                    teacher.getId(),
                    status,
                    normalizedSearch,
                    pageRequest
            );
        }

        return GroupPageResponse.builder()
                .content(groupPage.getContent().stream().map(g -> toListItem(g, teacher.getId())).toList())
                .page(page)
                .size(size)
                .totalElements(groupPage.getTotalElements())
                .totalPages(groupPage.getTotalPages())
                .last(groupPage.isLast())
                .build();
    }

    // ─── Create ───────────────────────────────────────────────────────────

    @Override
    @Transactional
    public GroupDetailResponse create(UUID userId, CreateGroupRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);

        validateSchedules(request.getSchedules());

        Group group = new Group();
        group.setTeacher(teacher);
        group.setName(request.getName().trim());
        group.setMonthlyFee(request.getMonthlyFee());
        group.setPaymentDueType(request.getPaymentDueType());
        group.setLessonDurationMinutes(request.getLessonDurationMinutes());
        group.setNotes(blankToNull(request.getNotes()));
        group.setStatus(GroupStatus.ACTIVE);
        group = groupRepository.save(group);

        List<GroupSchedule> schedules = buildSchedules(group, teacher, request.getSchedules());
        scheduleRepository.saveAll(schedules);
        group.setSchedules(schedules);

        return toDetail(group, List.of());
    }

    // ─── Get ──────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public GroupDetailResponse get(UUID userId, UUID groupId) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        Group group = findOwned(groupId, teacher.getId());

        List<GroupSchedule> schedules = scheduleRepository
                .findAllByGroupIdAndTeacherId(groupId, teacher.getId());
        List<GroupStudent> activeMembers = groupStudentRepository
                .findActiveMembersByGroupId(groupId, teacher.getId());

        group.setSchedules(schedules);
        return toDetail(group, activeMembers);
    }

    // ─── Update ───────────────────────────────────────────────────────────

    @Override
    @Transactional
    public GroupDetailResponse update(UUID userId, UUID groupId, UpdateGroupRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        Group group = findOwned(groupId, teacher.getId());

        if (request.getName()                  != null) group.setName(request.getName().trim());
        if (request.getMonthlyFee()            != null) group.setMonthlyFee(request.getMonthlyFee());
        if (request.getPaymentDueType()        != null) group.setPaymentDueType(request.getPaymentDueType());
        if (request.getLessonDurationMinutes() != null) group.setLessonDurationMinutes(request.getLessonDurationMinutes());
        if (request.getStatus()                != null) group.setStatus(request.getStatus());
        if (request.getNotes()                 != null) group.setNotes(blankToNull(request.getNotes()));
        groupRepository.save(group);

        // Schedule replacement — only if provided
        List<GroupSchedule> schedules;
        if (request.getSchedules() != null) {
            validateSchedules(request.getSchedules());
            scheduleRepository.deleteAllByGroupIdAndTeacherId(groupId, teacher.getId());
            schedules = buildSchedules(group, teacher, request.getSchedules());
            scheduleRepository.saveAll(schedules);
        } else {
            schedules = scheduleRepository.findAllByGroupIdAndTeacherId(groupId, teacher.getId());
        }

        List<GroupStudent> activeMembers = groupStudentRepository
                .findActiveMembersByGroupId(groupId, teacher.getId());
        group.setSchedules(schedules);
        return toDetail(group, activeMembers);
    }

    // ─── Add Student ──────────────────────────────────────────────────────

    @Override
    @Transactional
    public GroupStudentItemResponse addStudent(UUID userId, UUID groupId, AddStudentToGroupRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        Group group = findOwned(groupId, teacher.getId());

        // Verify the student belongs to this teacher's tenant
        StudentProfile student = studentRepository
                .findByIdAndTeacherId(request.getStudentId(), teacher.getId())
                .orElseThrow(() -> ApiException.notFound("Student not found"));

        // Enforce one-active-group-per-student constraint
        groupStudentRepository.findActiveByStudentId(student.getId(), teacher.getId())
                .ifPresent(existing -> {
                    throw ApiException.conflict(
                        "Student is already in an active group: " + existing.getGroup().getName());
                });

        GroupStudent membership = new GroupStudent();
        membership.setGroup(group);
        membership.setTeacher(teacher);
        membership.setStudent(student);
        membership.setCustomMonthlyFee(request.getCustomMonthlyFee());
        membership.setStatus(GroupStudentStatus.ACTIVE);
        membership = groupStudentRepository.save(membership);

        return toStudentItem(membership, group.getMonthlyFee());
    }

    // ─── Remove Student ───────────────────────────────────────────────────

    @Override
    @Transactional
    public void removeStudent(UUID userId, UUID groupId, UUID studentId) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        findOwned(groupId, teacher.getId()); // verify group belongs to teacher

        GroupStudent membership = groupStudentRepository
                .findByGroupAndStudentAndTeacher(groupId, studentId, teacher.getId())
                .orElseThrow(() -> ApiException.notFound("Membership not found"));

        membership.markLeft();
        groupStudentRepository.save(membership);
    }

    // ─── Private helpers ──────────────────────────────────────────────────

    private Group findOwned(UUID groupId, UUID teacherId) {
        return groupRepository.findByIdAndTeacherId(groupId, teacherId)
                .orElseThrow(() -> ApiException.notFound("Group not found"));
    }

    private void validateSchedules(List<GroupScheduleRequest> schedules) {
        for (GroupScheduleRequest s : schedules) {
            if (s.getEndTime() != null && s.getStartTime() != null
                    && !s.getEndTime().isAfter(s.getStartTime())) {
                throw ApiException.badRequest(
                    "Schedule end time must be after start time (weekday " + s.getWeekday() + ")");
            }
        }
    }

    private List<GroupSchedule> buildSchedules(Group group, TeacherProfile teacher,
                                                List<GroupScheduleRequest> requests) {
        return requests.stream().map(req -> {
            GroupSchedule gs = new GroupSchedule();
            gs.setGroup(group);
            gs.setTeacher(teacher);
            gs.setWeekday(req.getWeekday());
            gs.setStartTime(req.getStartTime());
            gs.setEndTime(req.getEndTime());
            gs.setActive(true);
            return gs;
        }).toList();
    }

    private GroupListItemResponse toListItem(Group g, UUID teacherId) {
        long activeCount = groupStudentRepository
                .findActiveMembersByGroupId(g.getId(), teacherId).size();
        return GroupListItemResponse.builder()
                .id(g.getId().toString())
                .name(g.getName())
                .status(g.getStatus().name())
                .monthlyFee(g.getMonthlyFee())
                .paymentDueType(g.getPaymentDueType().name())
                .lessonDurationMinutes(g.getLessonDurationMinutes())
                .activeStudentCount(activeCount)
                .createdAt(g.getCreatedAt())
                .build();
    }

    private GroupDetailResponse toDetail(Group g, List<GroupStudent> members) {
        return GroupDetailResponse.builder()
                .id(g.getId().toString())
                .name(g.getName())
                .status(g.getStatus().name())
                .monthlyFee(g.getMonthlyFee())
                .paymentDueType(g.getPaymentDueType().name())
                .lessonDurationMinutes(g.getLessonDurationMinutes())
                .notes(g.getNotes())
                .createdAt(g.getCreatedAt())
                .updatedAt(g.getUpdatedAt())
                .schedules(g.getSchedules().stream().map(this::toScheduleResponse).toList())
                .activeStudents(members.stream()
                        .map(m -> toStudentItem(m, g.getMonthlyFee()))
                        .toList())
                .build();
    }

    private GroupScheduleResponse toScheduleResponse(GroupSchedule gs) {
        String dayName = DayOfWeek.of(gs.getWeekday()).getDisplayName(
                java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH);
        return GroupScheduleResponse.builder()
                .id(gs.getId().toString())
                .weekday(gs.getWeekday())
                .weekdayName(dayName)
                .startTime(gs.getStartTime())
                .endTime(gs.getEndTime())
                .active(gs.isActive())
                .build();
    }

    private GroupStudentItemResponse toStudentItem(GroupStudent m, java.math.BigDecimal groupFee) {
        StudentProfile s = m.getStudent();
        java.math.BigDecimal effective = m.getCustomMonthlyFee() != null
                ? m.getCustomMonthlyFee() : groupFee;
        return GroupStudentItemResponse.builder()
                .membershipId(m.getId().toString())
                .studentId(s.getId().toString())
                .firstName(s.getFirstName())
                .lastName(s.getLastName())
                .fullName(s.getFullName())
                .effectiveMonthlyFee(effective)
                .customMonthlyFee(m.getCustomMonthlyFee())
                .joinedAt(m.getJoinedAt())
                .status(m.getStatus().name())
                .build();
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}
