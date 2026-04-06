package uz.mentr.api.student;

/**
 * Student enrollment status within a teacher's roster.
 * Stored as a PostgreSQL native enum (student_status).
 */
public enum StudentStatus {
    ACTIVE,
    INACTIVE
}
