package uz.mentr.api.notification;

import uz.mentr.api.homework.Homework;
import uz.mentr.api.lesson.Lesson;
import uz.mentr.api.notification.dto.NotificationPageResponse;
import uz.mentr.api.notification.dto.NotificationResponse;
import uz.mentr.api.test.Test;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.util.Collection;
import java.util.UUID;

public interface NotificationService {

    NotificationPageResponse list(UUID userId, NotificationEventType eventType, boolean unreadOnly, int page, int size);

    NotificationResponse markRead(UUID userId, UUID notificationId);

    int markAllRead(UUID userId);

    void notifyLessonCancelled(TeacherProfile teacher, Lesson lesson);

    void notifyHomeworkAssigned(TeacherProfile teacher, Homework homework);

    void notifyTestResultsPublished(TeacherProfile teacher, Test test, Collection<StudentProfile> affectedStudents);

    void notifyAttendanceAbsent(TeacherProfile teacher, Lesson lesson, Collection<StudentProfile> absentStudents);
}
