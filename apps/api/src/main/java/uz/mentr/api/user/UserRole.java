package uz.mentr.api.user;

/**
 * User roles for the mentr.uz platform.
 * <p>
 * Stored as TEXT in PostgreSQL using a native enum type {@code user_role}.
 * The @Enumerated(EnumType.STRING) annotation ensures the string value
 * (e.g. "TEACHER") is persisted — not the ordinal.
 */
public enum UserRole {
    SUPER_ADMIN,
    TEACHER,
    PARENT,
    STUDENT
}
