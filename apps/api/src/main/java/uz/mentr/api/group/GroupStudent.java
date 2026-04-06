package uz.mentr.api.group;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Student membership in a group with full lifecycle tracking.
 * Maps to {@code group_students}.
 * <p>
 * A student moves through: (none) → ACTIVE → LEFT or ARCHIVED.
 * The partial unique index {@code uq_group_students_active_per_student}
 * enforces that a student has at most one ACTIVE membership at a time
 * within a teacher's tenant.
 */
@Entity
@Table(
    name = "group_students",
    indexes = {
        @Index(name = "idx_group_students_teacher_id", columnList = "teacher_id"),
        @Index(name = "idx_group_students_group_id",   columnList = "group_id"),
        @Index(name = "idx_group_students_student_id", columnList = "student_id")
    },
    uniqueConstraints = @UniqueConstraint(
        name = "uq_group_students_membership",
        columnNames = {"group_id", "student_id"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"group", "teacher", "student"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class GroupStudent extends BaseEntityWithId {

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_group_students_group"))
    private Group group;

    /** Denormalized — enables tenant-scoped queries without joining groups. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_group_students_teacher"))
    private TeacherProfile teacher;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_group_students_student"))
    private StudentProfile student;

    /** If set, overrides group.monthlyFee for this student. */
    @Column(name = "custom_monthly_fee", precision = 12, scale = 2)
    private BigDecimal customMonthlyFee;

    @Column(name = "joined_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant joinedAt;

    /** Set when student leaves the group. */
    @Column(name = "left_at", columnDefinition = "TIMESTAMPTZ")
    private Instant leftAt;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "status", nullable = false, columnDefinition = "group_student_status")
    private GroupStudentStatus status = GroupStudentStatus.ACTIVE;

    @PrePersist
    protected void onPersist() {
        super.onCreate();
        if (this.joinedAt == null) {
            this.joinedAt = Instant.now();
        }
    }

    /** Mark this student as having left the group. */
    public void markLeft() {
        this.status = GroupStudentStatus.LEFT;
        this.leftAt = Instant.now();
    }

    public boolean isActive() {
        return status == GroupStudentStatus.ACTIVE && leftAt == null;
    }
}
