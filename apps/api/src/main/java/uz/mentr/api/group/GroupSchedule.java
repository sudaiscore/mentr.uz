package uz.mentr.api.group;

import jakarta.persistence.*;
import lombok.*;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.user.profile.TeacherProfile;

import java.time.LocalTime;

/**
 * Recurring weekly schedule slot for a group.
 * Maps to {@code group_schedules}.
 * <p>
 * weekday: 1=Monday, 2=Tuesday, … 7=Sunday (ISO 8601).
 * Enforced by DB CHECK constraint and service-layer validation.
 */
@Entity
@Table(
    name = "group_schedules",
    indexes = {
        @Index(name = "idx_group_schedules_group_id",   columnList = "group_id"),
        @Index(name = "idx_group_schedules_teacher_id", columnList = "teacher_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"group", "teacher"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class GroupSchedule extends BaseEntityWithId {

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_group_schedules_group"))
    private Group group;

    /** Denormalized for efficient teacher-scoped schedule queries. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_group_schedules_teacher"))
    private TeacherProfile teacher;

    /** ISO weekday: 1 = Monday, 7 = Sunday. */
    @Column(name = "weekday", nullable = false)
    private int weekday;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "is_active", nullable = false)
    private boolean isActive = true;
}
