package uz.mentr.api.user.profile;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.student.StudentStatus;
import uz.mentr.api.user.User;

/**
 * Canonical student entity — maps to {@code student_profiles}.
 * <p>
 * A student belongs to exactly one teacher (tenant). They may optionally
 * have a platform {@link User} account ({@code user_id} nullable).
 * <p>
 * <strong>Tenant isolation invariant:</strong> always query with
 * {@code teacher.id} — never fetch by {@code id} alone. Use
 * {@code StudentProfileRepository.findByIdAndTeacherId}.
 * <p>
 * Future modules (payments, homework, tests, groups, attendance)
 * will reference this entity's {@code id} as their student FK.
 */
@Entity
@Table(
    name = "student_profiles",
    indexes = {
        @Index(name = "idx_student_profiles_teacher_id",     columnList = "teacher_id"),
        @Index(name = "idx_student_profiles_status",         columnList = "status"),
        @Index(name = "idx_student_profiles_name",           columnList = "last_name, first_name"),
        @Index(name = "idx_student_profiles_teacher_status", columnList = "teacher_id, status")
    },
    uniqueConstraints = @UniqueConstraint(name = "uq_student_profiles_user", columnNames = "user_id")
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"teacher", "user"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class StudentProfile extends BaseEntityWithId {

    // ─── Optional account link ────────────────────────────────────────────
    /** Null until the student creates a platform account. */
    @EqualsAndHashCode.Include
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true,
                foreignKey = @ForeignKey(name = "fk_student_profiles_user"))
    private User user;

    // ─── Tenant ownership (REQUIRED) ──────────────────────────────────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_student_profiles_teacher"))
    private TeacherProfile teacher;

    // ─── Core fields ──────────────────────────────────────────────────────
    @Column(name = "first_name", nullable = false, length = 120)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 120)
    private String lastName;

    @Column(name = "phone", length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "status", nullable = false, columnDefinition = "student_status")
    private StudentStatus status = StudentStatus.ACTIVE;

    @Column(name = "notes")
    private String notes;

    // ─── Convenience ──────────────────────────────────────────────────────
    public String getFullName() {
        return firstName + " " + lastName;
    }
}
