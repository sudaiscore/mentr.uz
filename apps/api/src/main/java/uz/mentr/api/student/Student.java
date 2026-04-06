package uz.mentr.api.student;

/**
 * SUPERSEDED — this class was introduced in a discarded refactoring
 * that mapped students to a separate {@code students} table.
 *
 * <p>The canonical student entity is
 * {@link uz.mentr.api.user.profile.StudentProfile}, which maps to the
 * {@code student_profiles} table. Use that class for all student operations.
 *
 * <p>This file is intentionally kept as a non-entity shell to prevent
 * accidental re-introduction.
 */
public final class Student {
    private Student() {}
}
