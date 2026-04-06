package uz.mentr.api.notification;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.mentr.api.attendance.AttendanceRecord;
import uz.mentr.api.attendance.AttendanceRepository;
import uz.mentr.api.attendance.AttendanceStatus;
import uz.mentr.api.common.exception.ApiException;
import uz.mentr.api.group.GroupStudentRepository;
import uz.mentr.api.homework.Homework;
import uz.mentr.api.lesson.Lesson;
import uz.mentr.api.notification.dto.NotificationPageResponse;
import uz.mentr.api.notification.dto.NotificationResponse;
import uz.mentr.api.parentlink.StudentParent;
import uz.mentr.api.parentlink.StudentParentRepository;
import uz.mentr.api.telegram.TelegramService;
import uz.mentr.api.test.Test;
import uz.mentr.api.user.User;
import uz.mentr.api.user.UserRole;
import uz.mentr.api.user.profile.ParentProfile;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final NotificationDeliveryLogRepository notificationDeliveryLogRepository;
    private final NotificationPreferenceService notificationPreferenceService;
    private final StudentParentRepository studentParentRepository;
    private final GroupStudentRepository groupStudentRepository;
    private final AttendanceRepository attendanceRepository;
    private final TelegramService telegramService;

    @Override
    @Transactional(readOnly = true)
    public NotificationPageResponse list(UUID userId, NotificationEventType eventType, boolean unreadOnly, int page, int size) {
        size = Math.min(size, 100);

        Page<Notification> notificationPage;
        if (eventType != null && unreadOnly) {
            notificationPage = notificationRepository.findUnreadPageByUserIdAndEventType(
                    userId,
                    eventType,
                    PageRequest.of(page, size)
            );
        } else if (eventType != null) {
            notificationPage = notificationRepository.findPageByUserIdAndEventType(
                    userId,
                    eventType,
                    PageRequest.of(page, size)
            );
        } else if (unreadOnly) {
            notificationPage = notificationRepository.findUnreadPageByUserId(
                    userId,
                    PageRequest.of(page, size)
            );
        } else {
            notificationPage = notificationRepository.findPageByUserId(
                    userId,
                    PageRequest.of(page, size)
            );
        }

        return NotificationPageResponse.builder()
                .content(notificationPage.getContent().stream().map(this::toResponse).toList())
                .page(page)
                .size(size)
                .totalElements(notificationPage.getTotalElements())
                .totalPages(notificationPage.getTotalPages())
                .last(notificationPage.isLast())
                .build();
    }

    @Override
    @Transactional
    public NotificationResponse markRead(UUID userId, UUID notificationId) {
        Notification notification = notificationRepository.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> ApiException.notFound("Notification not found"));

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }

        return toResponse(notification);
    }

    @Override
    @Transactional
    public int markAllRead(UUID userId) {
        return notificationRepository.markAllReadByUserId(userId, Instant.now());
    }

    @Override
    @Transactional
    public void notifyLessonCancelled(TeacherProfile teacher, Lesson lesson) {
        if (lesson.getGroup() == null) {
            return;
        }

        List<StudentProfile> students = resolveActiveGroupStudents(lesson.getGroup().getId(), teacher.getId());
        if (students.isEmpty()) {
            return;
        }

        String title = "Lesson cancelled";
        notifyStudents(
                teacher,
                students,
                NotificationEventType.lesson_cancelled,
                "lesson",
                lesson.getId(),
                ignored -> title,
                ignored -> {
                    String reasonText = normalizeSentence(lesson.getCancellationReason());
                    String body = lesson.getGroup().getName() + " lesson on " + lesson.getLessonDate() + " has been cancelled.";
                    return reasonText != null ? body + " Reason: " + reasonText : body;
                }
        );
        notifyParents(
                teacher,
                students,
                NotificationEventType.lesson_cancelled,
                "lesson",
                lesson.getId(),
                ignored -> title,
                children -> {
                    String body = children.size() == 1
                            ? children.get(0).getFullName() + " has a cancelled lesson for " + lesson.getGroup().getName()
                            + " on " + lesson.getLessonDate() + "."
                            : "A lesson for " + formatStudentNames(children) + " in " + lesson.getGroup().getName()
                            + " on " + lesson.getLessonDate() + " has been cancelled.";
                    String reasonText = normalizeSentence(lesson.getCancellationReason());
                    return reasonText != null ? body + " Reason: " + reasonText : body;
                }
        );
    }

    @Override
    @Transactional
    public void notifyHomeworkAssigned(TeacherProfile teacher, Homework homework) {
        List<StudentProfile> students = homework.isGroupAssignment()
                ? resolveActiveGroupStudents(homework.getGroup().getId(), teacher.getId())
                : uniqueStudents(List.of(homework.getStudent()));
        if (students.isEmpty()) {
            return;
        }

        String title = "Homework assigned";
        notifyStudents(
                teacher,
                students,
                NotificationEventType.homework_assigned,
                "homework",
                homework.getId(),
                ignored -> title,
                ignored -> {
                    if (homework.isGroupAssignment()) {
                        return "New homework \"" + homework.getTitle() + "\" was assigned for "
                                + homework.getGroup().getName() + ".";
                    }
                    return "New homework \"" + homework.getTitle() + "\" was assigned to you.";
                }
        );
        notifyParents(
                teacher,
                students,
                NotificationEventType.homework_assigned,
                "homework",
                homework.getId(),
                ignored -> title,
                children -> {
                    if (children.size() == 1) {
                        return children.get(0).getFullName() + " has new homework: \"" + homework.getTitle() + "\".";
                    }
                    return "New homework \"" + homework.getTitle() + "\" was assigned for "
                            + formatStudentNames(children) + ".";
                }
        );
    }

    @Override
    @Transactional
    public void notifyTestResultsPublished(TeacherProfile teacher, Test test, Collection<StudentProfile> affectedStudents) {
        List<StudentProfile> students = uniqueStudents(affectedStudents);
        if (students.isEmpty()) {
            return;
        }

        String title = "Test results published";
        notifyStudents(
                teacher,
                students,
                NotificationEventType.test_result_published,
                "test",
                test.getId(),
                ignored -> title,
                ignored -> "Results for \"" + test.getTitle() + "\" are now available."
        );
        notifyParents(
                teacher,
                students,
                NotificationEventType.test_result_published,
                "test",
                test.getId(),
                ignored -> title,
                children -> children.size() == 1
                        ? children.get(0).getFullName() + " has a new result for \"" + test.getTitle() + "\"."
                        : "New test results for \"" + test.getTitle() + "\" are available for "
                        + formatStudentNames(children) + "."
        );
    }

    @Override
    @Transactional
    public void notifyAttendanceAbsent(TeacherProfile teacher, Lesson lesson, Collection<StudentProfile> absentStudents) {
        List<StudentProfile> students = uniqueStudents(absentStudents);
        if (students.isEmpty()) {
            return;
        }

        String lessonLabel = lesson.getGroup() != null ? lesson.getGroup().getName() : "your lesson";
        String title = "Attendance marked absent";
        notifyStudents(
                teacher,
                students,
                NotificationEventType.attendance_absent,
                "lesson",
                lesson.getId(),
                ignored -> title,
                ignored -> "You were marked absent for " + lessonLabel + " on " + lesson.getLessonDate() + "."
        );
        notifyParents(
                teacher,
                students,
                NotificationEventType.attendance_absent,
                "lesson",
                lesson.getId(),
                ignored -> title,
                children -> children.size() == 1
                        ? children.get(0).getFullName() + " was marked absent for " + lessonLabel
                        + " on " + lesson.getLessonDate() + "."
                        : formatStudentNames(children) + " were marked absent for " + lessonLabel
                        + " on " + lesson.getLessonDate() + "."
        );

        List<StudentProfile> streakStudents = students.stream()
                .filter(student -> consecutiveAbsenceCount(student, teacher.getId()) == 3)
                .toList();
        if (streakStudents.isEmpty()) {
            return;
        }

        String streakTitle = "Attendance streak alert";
        notifyStudents(
                teacher,
                streakStudents,
                NotificationEventType.attendance_streak_absent,
                "lesson",
                lesson.getId(),
                ignored -> streakTitle,
                ignored -> "You have been marked absent for 3 lessons in a row."
        );
        notifyParents(
                teacher,
                streakStudents,
                NotificationEventType.attendance_streak_absent,
                "lesson",
                lesson.getId(),
                ignored -> streakTitle,
                children -> children.size() == 1
                        ? children.get(0).getFullName() + " has been absent for 3 lessons in a row."
                        : formatStudentNames(children) + " have been absent for 3 lessons in a row."
        );
    }

    private void notifyStudents(
            TeacherProfile teacher,
            Collection<StudentProfile> students,
            NotificationEventType eventType,
            String relatedEntityType,
            UUID relatedEntityId,
            Function<StudentProfile, String> titleFactory,
            Function<StudentProfile, String> bodyFactory
    ) {
        if (!notificationPreferenceService.isInAppEnabled(teacher.getId(), UserRole.STUDENT, eventType)) {
            return;
        }

        for (StudentProfile student : uniqueStudents(students)) {
            User user = student.getUser();
            if (user == null || !user.isActive() || user.getRole() != UserRole.STUDENT) {
                continue;
            }

            createNotification(
                    teacher,
                    user,
                    UserRole.STUDENT,
                    eventType,
                    titleFactory.apply(student),
                    bodyFactory.apply(student),
                    relatedEntityType,
                    relatedEntityId
            );
        }
    }

    private void notifyParents(
            TeacherProfile teacher,
            Collection<StudentProfile> students,
            NotificationEventType eventType,
            String relatedEntityType,
            UUID relatedEntityId,
            Function<List<StudentProfile>, String> titleFactory,
            Function<List<StudentProfile>, String> bodyFactory
    ) {
        if (!notificationPreferenceService.isInAppEnabled(teacher.getId(), UserRole.PARENT, eventType)) {
            return;
        }

        for (ParentNotificationTarget target : resolveLinkedParents(students)) {
            User user = target.parent().getUser();
            if (user == null || !user.isActive() || user.getRole() != UserRole.PARENT) {
                continue;
            }

            createNotification(
                    teacher,
                    user,
                    UserRole.PARENT,
                    eventType,
                    titleFactory.apply(target.children()),
                    bodyFactory.apply(target.children()),
                    relatedEntityType,
                    relatedEntityId
            );
        }
    }

    private void createNotification(
            TeacherProfile teacher,
            User user,
            UserRole targetRole,
            NotificationEventType eventType,
            String title,
            String body,
            String relatedEntityType,
            UUID relatedEntityId
    ) {
        Instant now = Instant.now();

        Notification notification = new Notification();
        notification.setTeacher(teacher);
        notification.setUser(user);
        notification.setEventType(eventType);
        notification.setTitle(title);
        notification.setBody(body);
        notification.setRelatedEntityType(relatedEntityType);
        notification.setRelatedEntityId(relatedEntityId);
        notification.setChannel(NotificationChannel.in_app);
        notification.setRead(false);
        notification.setSentAt(now);
        notification = notificationRepository.save(notification);

        NotificationDeliveryLog deliveryLog = new NotificationDeliveryLog();
        deliveryLog.setNotification(notification);
        deliveryLog.setChannel(NotificationChannel.in_app);
        deliveryLog.setStatus(NotificationDeliveryStatus.sent);
        deliveryLog.setSentAt(now);
        notificationDeliveryLogRepository.save(deliveryLog);

        telegramService.deliverNotification(notification, targetRole);
    }

    private List<StudentProfile> resolveActiveGroupStudents(UUID groupId, UUID teacherId) {
        return uniqueStudents(groupStudentRepository.findActiveMembersByGroupId(groupId, teacherId)
                .stream()
                .map(groupStudent -> groupStudent.getStudent())
                .toList());
    }

    private List<StudentProfile> uniqueStudents(Collection<StudentProfile> students) {
        Map<UUID, StudentProfile> unique = new LinkedHashMap<>();
        for (StudentProfile student : students) {
            if (student == null) {
                continue;
            }
            unique.putIfAbsent(student.getId(), student);
        }
        return new ArrayList<>(unique.values());
    }

    private List<ParentNotificationTarget> resolveLinkedParents(Collection<StudentProfile> students) {
        List<StudentProfile> uniqueStudents = uniqueStudents(students);
        if (uniqueStudents.isEmpty()) {
            return List.of();
        }

        Set<UUID> studentIds = uniqueStudents.stream()
                .map(StudentProfile::getId)
                .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
        Map<UUID, StudentProfile> studentsById = uniqueStudents.stream()
                .collect(java.util.stream.Collectors.toMap(StudentProfile::getId, Function.identity()));

        Map<UUID, ParentProfile> parentsById = new LinkedHashMap<>();
        Map<UUID, LinkedHashMap<UUID, StudentProfile>> childrenByParentId = new LinkedHashMap<>();

        for (StudentParent link : studentParentRepository.findAllByStudentIdInWithParentAndStudent(studentIds)) {
            ParentProfile parent = link.getParent();
            StudentProfile student = studentsById.get(link.getStudent().getId());
            if (parent == null || parent.getUser() == null || student == null) {
                continue;
            }

            parentsById.putIfAbsent(parent.getId(), parent);
            childrenByParentId
                    .computeIfAbsent(parent.getId(), ignored -> new LinkedHashMap<>())
                    .putIfAbsent(student.getId(), student);
        }

        return parentsById.entrySet().stream()
                .map(entry -> new ParentNotificationTarget(
                        entry.getValue(),
                        new ArrayList<>(childrenByParentId.getOrDefault(entry.getKey(), new LinkedHashMap<>()).values())
                ))
                .filter(target -> !target.children().isEmpty())
                .toList();
    }

    private int consecutiveAbsenceCount(StudentProfile student, UUID teacherId) {
        List<AttendanceRecord> history = attendanceRepository.findStudentHistory(student.getId(), teacherId);
        int count = 0;
        for (AttendanceRecord record : history) {
            if (record.getStatus() != AttendanceStatus.ABSENT) {
                break;
            }
            count++;
        }
        return count;
    }

    private String formatStudentNames(List<StudentProfile> students) {
        return students.stream()
                .map(StudentProfile::getFullName)
                .distinct()
                .collect(java.util.stream.Collectors.joining(", "));
    }

    private String normalizeSentence(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        return text.trim();
    }

    private NotificationResponse toResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId().toString())
                .eventType(notification.getEventType().name())
                .title(notification.getTitle())
                .body(notification.getBody())
                .relatedEntityType(notification.getRelatedEntityType())
                .relatedEntityId(notification.getRelatedEntityId() != null
                        ? notification.getRelatedEntityId().toString()
                        : null)
                .channel(notification.getChannel().name())
                .read(notification.isRead())
                .readAt(notification.getReadAt())
                .scheduledFor(notification.getScheduledFor())
                .sentAt(notification.getSentAt())
                .createdAt(notification.getCreatedAt())
                .build();
    }

    private record ParentNotificationTarget(ParentProfile parent, List<StudentProfile> children) {
    }
}

