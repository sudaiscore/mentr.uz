package uz.mentr.api.attendance;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.access.AccessScopeService;
import uz.mentr.api.attendance.dto.*;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.group.GroupStudent;
import uz.mentr.api.group.GroupStudentRepository;
import uz.mentr.api.lesson.Lesson;
import uz.mentr.api.lesson.LessonRepository;
import uz.mentr.api.notification.NotificationService;
import uz.mentr.api.student.StudentRepository;
import uz.mentr.api.teacher.TeacherServiceImpl;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttendanceServiceImpl implements AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final LessonRepository lessonRepository;
    private final GroupStudentRepository groupStudentRepository;
    private final StudentRepository studentRepository;
    private final TeacherServiceImpl teacherService;
    private final NotificationService notificationService;
    private final AccessScopeService accessScopeService;

    @Override
    @Transactional
    public List<AttendanceItemResponse> bulkMark(UUID userId, UUID lessonId,
                                                 MarkAttendanceBulkRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        Lesson lesson = findOwnedLesson(lessonId, teacher.getId());

        if (lesson.getGroup() == null) {
            throw ApiException.badRequest("Lesson is not linked to a group - cannot bulk-mark attendance");
        }

        Set<UUID> eligibleStudentIds = groupStudentRepository
                .findAllActiveByGroupIdAndTeacherId(lesson.getGroup().getId(), teacher.getId())
                .stream()
                .map(gs -> gs.getStudent().getId())
                .collect(Collectors.toSet());

        Set<UUID> requestedStudentIds = request.getItems().stream()
                .map(MarkAttendanceItemRequest::getStudentId)
                .collect(Collectors.toSet());

        Set<UUID> invalid = new HashSet<>(requestedStudentIds);
        invalid.removeAll(eligibleStudentIds);
        if (!invalid.isEmpty()) {
            throw ApiException.badRequest(
                    "The following student IDs do not belong to this group: " + invalid);
        }

        Map<UUID, AttendanceRecord> existingByStudentId = attendanceRepository
                .findAllByLessonIdAndStudentIdIn(lessonId, requestedStudentIds)
                .stream()
                .collect(Collectors.toMap(ar -> ar.getStudent().getId(), ar -> ar));
        Map<UUID, AttendanceStatus> previousStatusByStudentId = existingByStudentId.entrySet()
                .stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> entry.getValue().getStatus()));

        Map<UUID, StudentProfile> studentsById = studentRepository
                .findAllById(requestedStudentIds)
                .stream()
                .collect(Collectors.toMap(StudentProfile::getId, s -> s));

        List<AttendanceRecord> toSave = request.getItems().stream().map(item -> {
            AttendanceRecord record = existingByStudentId.get(item.getStudentId());
            if (record != null) {
                record.updateStatus(item.getStatus(), item.getNotes());
            } else {
                record = new AttendanceRecord();
                record.setTeacher(teacher);
                record.setLesson(lesson);
                record.setStudent(studentsById.get(item.getStudentId()));
                record.setStatus(item.getStatus());
                record.setNotes(item.getNotes());
            }
            return record;
        }).toList();

        List<AttendanceRecord> saved = attendanceRepository.saveAll(toSave);

        List<StudentProfile> newlyAbsentStudents = request.getItems().stream()
                .filter(item -> item.getStatus() == AttendanceStatus.ABSENT)
                .filter(item -> previousStatusByStudentId.get(item.getStudentId()) != AttendanceStatus.ABSENT)
                .map(item -> studentsById.get(item.getStudentId()))
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (!newlyAbsentStudents.isEmpty()) {
            notificationService.notifyAttendanceAbsent(teacher, lesson, newlyAbsentStudents);
        }

        return saved.stream().map(ar -> toItemResponse(ar, ar.getStudent())).toList();
    }

    @Override
    @Transactional
    public AttendanceItemResponse updateSingle(UUID userId, UUID attendanceId,
                                               UpdateAttendanceRequest request) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);

        AttendanceRecord record = attendanceRepository.findByIdAndTeacherId(attendanceId, teacher.getId())
                .orElseThrow(() -> ApiException.notFound("Attendance record not found"));

        AttendanceStatus previousStatus = record.getStatus();
        record.updateStatus(request.getStatus(), request.getNotes());
        record = attendanceRepository.save(record);

        if (request.getStatus() == AttendanceStatus.ABSENT && previousStatus != AttendanceStatus.ABSENT) {
            notificationService.notifyAttendanceAbsent(teacher, record.getLesson(), List.of(record.getStudent()));
        }

        return toItemResponse(record, record.getStudent());
    }

    @Override
    @Transactional(readOnly = true)
    public LessonAttendanceResponse getLessonAttendance(UUID userId, UUID lessonId) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);
        Lesson lesson = findOwnedLesson(lessonId, teacher.getId());

        if (lesson.getGroup() == null) {
            throw ApiException.badRequest("Lesson is not linked to a group");
        }

        List<GroupStudent> activeMembers = groupStudentRepository
                .findActiveMembersByGroupId(lesson.getGroup().getId(), teacher.getId());

        Map<UUID, AttendanceRecord> recordByStudentId = attendanceRepository
                .findAllByLessonIdAndTeacherId(lessonId, teacher.getId())
                .stream()
                .collect(Collectors.toMap(ar -> ar.getStudent().getId(), ar -> ar));

        List<AttendanceItemResponse> students = activeMembers.stream().map(gs -> {
            StudentProfile student = gs.getStudent();
            AttendanceRecord record = recordByStudentId.get(student.getId());
            return record != null
                    ? toItemResponse(record, student)
                    : toUnmarkedItem(student);
        }).toList();

        long markedCount = students.stream().filter(s -> s.getStatus() != null).count();

        return LessonAttendanceResponse.builder()
                .lessonId(lesson.getId().toString())
                .lessonDate(lesson.getLessonDate())
                .startDatetime(lesson.getStartDatetime())
                .groupId(lesson.getGroup().getId().toString())
                .groupName(lesson.getGroup().getName())
                .totalStudents(students.size())
                .markedCount((int) markedCount)
                .students(students)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentAttendanceHistoryItem> getStudentHistory(AuthenticatedPrincipal principal, UUID studentId) {
        accessScopeService.assertSupportedReadRole(principal.role());
        StudentProfile student = accessScopeService.resolveAccessibleStudent(principal, studentId);

        return attendanceRepository
                .findStudentHistory(student.getId(), student.getTeacher().getId())
                .stream()
                .map(ar -> StudentAttendanceHistoryItem.builder()
                        .attendanceId(ar.getId().toString())
                        .lessonId(ar.getLesson().getId().toString())
                        .lessonDate(ar.getLesson().getLessonDate())
                        .startDatetime(ar.getLesson().getStartDatetime())
                        .groupId(ar.getLesson().getGroup() != null
                                ? ar.getLesson().getGroup().getId().toString() : null)
                        .groupName(ar.getLesson().getGroup() != null
                                ? ar.getLesson().getGroup().getName() : null)
                        .status(ar.getStatus().name())
                        .notes(ar.getNotes())
                        .markedAt(ar.getMarkedAt())
                        .build())
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public GroupAttendanceSummaryResponse getGroupSummary(UUID userId, UUID groupId) {
        TeacherProfile teacher = teacherService.resolveTeacher(userId);

        var group = groupStudentRepository.findActiveMembersByGroupId(groupId, teacher.getId());
        int activeCount = group.size();

        List<AttendanceRecord> allRecords = attendanceRepository
                .findAllByGroupIdViaLesson(groupId, teacher.getId());

        Map<UUID, List<AttendanceRecord>> byLesson = allRecords.stream()
                .collect(Collectors.groupingBy(ar -> ar.getLesson().getId()));

        List<GroupAttendanceSummaryResponse.LessonSummaryRow> lessonRows = allRecords.stream()
                .map(AttendanceRecord::getLesson)
                .distinct()
                .sorted(Comparator.comparing(Lesson::getStartDatetime))
                .map(lesson -> {
                    List<AttendanceRecord> records = byLesson.getOrDefault(lesson.getId(), List.of());
                    int present = count(records, AttendanceStatus.PRESENT);
                    int absent = count(records, AttendanceStatus.ABSENT);
                    int late = count(records, AttendanceStatus.LATE);
                    int excused = count(records, AttendanceStatus.EXCUSED);
                    int total = activeCount;
                    int notMarked = Math.max(0, total - records.size());
                    double pct = total > 0
                            ? Math.round(((present + late) * 1000.0 / total)) / 10.0
                            : 0.0;

                    return GroupAttendanceSummaryResponse.LessonSummaryRow.builder()
                            .lessonId(lesson.getId().toString())
                            .lessonDate(lesson.getLessonDate())
                            .startDatetime(lesson.getStartDatetime())
                            .lessonStatus(lesson.getStatus().name())
                            .presentCount(present)
                            .absentCount(absent)
                            .lateCount(late)
                            .excusedCount(excused)
                            .notMarkedCount(notMarked)
                            .totalStudents(total)
                            .attendancePercent(pct)
                            .build();
                })
                .toList();

        String groupName = allRecords.isEmpty() ? "-"
                : allRecords.get(0).getLesson().getGroup() != null
                ? allRecords.get(0).getLesson().getGroup().getName() : "-";

        return GroupAttendanceSummaryResponse.builder()
                .groupId(groupId.toString())
                .groupName(groupName)
                .activeStudentCount(activeCount)
                .lessons(lessonRows)
                .build();
    }

    private Lesson findOwnedLesson(UUID lessonId, UUID teacherId) {
        return lessonRepository.findByIdAndTeacherId(lessonId, teacherId)
                .orElseThrow(() -> ApiException.notFound("Lesson not found"));
    }

    private AttendanceItemResponse toItemResponse(AttendanceRecord ar, StudentProfile student) {
        return AttendanceItemResponse.builder()
                .id(ar.getId().toString())
                .studentId(student.getId().toString())
                .firstName(student.getFirstName())
                .lastName(student.getLastName())
                .fullName(student.getFullName())
                .status(ar.getStatus().name())
                .notes(ar.getNotes())
                .markedAt(ar.getMarkedAt())
                .build();
    }

    private AttendanceItemResponse toUnmarkedItem(StudentProfile student) {
        return AttendanceItemResponse.builder()
                .id(null)
                .studentId(student.getId().toString())
                .firstName(student.getFirstName())
                .lastName(student.getLastName())
                .fullName(student.getFullName())
                .status(null)
                .notes(null)
                .markedAt(null)
                .build();
    }

    private int count(List<AttendanceRecord> records, AttendanceStatus status) {
        return (int) records.stream().filter(r -> r.getStatus() == status).count();
    }
}
