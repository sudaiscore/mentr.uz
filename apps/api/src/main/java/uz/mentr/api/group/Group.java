package uz.mentr.api.group;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.user.profile.TeacherProfile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * A teacher's lesson group.
 * <p>
 * Maps to the {@code groups} table.
 * Tenant owner: {@link #teacher} (TeacherProfile.id).
 * <p>
 * Future modules referencing this entity:
 * - lessons (group_id FK)
 * - attendance (via lesson → group)
 * - payments (group_id or group_student FK)
 */
@Entity
@Table(
    name = "groups",
    indexes = {
        @Index(name = "idx_groups_teacher_id",     columnList = "teacher_id"),
        @Index(name = "idx_groups_status",         columnList = "status"),
        @Index(name = "idx_groups_teacher_status", columnList = "teacher_id, status")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"teacher", "schedules", "memberships"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class Group extends BaseEntityWithId {

    // ─── Tenant ownership ─────────────────────────────────────────────────
    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_groups_teacher"))
    private TeacherProfile teacher;

    // ─── Core fields ──────────────────────────────────────────────────────
    @Column(name = "name", nullable = false, length = 255)
    private String name;

    @Column(name = "monthly_fee", nullable = false, precision = 12, scale = 2)
    private BigDecimal monthlyFee;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "payment_due_type", nullable = false, columnDefinition = "payment_due_type")
    private PaymentDueType paymentDueType;

    @Column(name = "lesson_duration_minutes", nullable = false)
    private int lessonDurationMinutes = 120;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "status", nullable = false, columnDefinition = "group_status")
    private GroupStatus status = GroupStatus.ACTIVE;

    @Column(name = "notes")
    private String notes;

    // ─── Relationships ────────────────────────────────────────────────────
    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL,
               fetch = FetchType.LAZY, orphanRemoval = true)
    private List<GroupSchedule> schedules = new ArrayList<>();

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<GroupStudent> memberships = new ArrayList<>();
}
