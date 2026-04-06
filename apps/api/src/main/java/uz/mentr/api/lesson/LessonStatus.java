package uz.mentr.api.lesson;

/** Lesson lifecycle status. Stored as PostgreSQL enum lesson_status. */
public enum LessonStatus {
    SCHEDULED,
    COMPLETED,
    CANCELLED,
    RESCHEDULED
}
