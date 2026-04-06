package uz.mentr.api.homework;

/**
 * Homework submission lifecycle status.
 * Stored as PostgreSQL enum homework_status.
 *
 * <p>ASSIGNED is the <em>implied</em> state — a homework record exists
 * but no submission row has been created yet for a student.
 * Once a submission is created, it starts at SUBMITTED.
 */
public enum HomeworkStatus {
    ASSIGNED,
    SUBMITTED,
    REVIEWED,
    RETURNED
}
