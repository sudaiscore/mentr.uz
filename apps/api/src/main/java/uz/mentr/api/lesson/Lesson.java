package uz.mentr.api.lesson;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.group.Group;
import uz.mentr.api.group.GroupSchedule;
import uz.mentr.api.user.profile.TeacherProfile;

import java.time.Instant;
import java.time.LocalDate;

/**
 * A single lesson occurrence for a teacher's group.
 * Maps to the {@code lessons} table.
 *
 * <p><strong>Tenant invariant:</strong> always query with {@code teacher.id}.
 * Use {@link LessonRepository#findByIdAndTeacherId}.
 *
 * <p><strong>Future FK consumers:</strong>
 * Attendance, homework, and topic import modules will add FKs to {@code lessons.id}.
 *
 * <p><strong>Timezone note:</strong> {@code startDatetime} and {@code endDatetime}
 * are stored as UTC. The generation service uses {@code Asia/Tashkent} (UTC+5) as the
 * default zone until per-teacher timezone support is added to {@code teacher_profiles}.
 */
@Entity
@Table(
    name = "lessons",
    indexes = {
        @Index(name = "idx_lessons_teacher_id",     columnList = "teacher_id"),
        @Index(name = "idx_lessons_group_id",        columnList = "group_id"),
        @Index(name = "idx_lessons_lesson_date",     columnList = "lesson_date"),
        @Index(name = "idx_lessons_start_datetime",  columnList = "start_datetime"),
        @Index(name = "idx_lessons_status",          columnList = "status"),
        @Index(name = "idx_lessons_teacher_date",    columnList = "teacher_id, lesson_date")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"teacher", "group", "createdFromSchedule"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class Lesson extends BaseEntityWithId {

    // ─── Tenant ownership ─────────────────────────────────────────────────
    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_lessons_teacher"))
    private TeacherProfile teacher;

    // ─── Group link (nullable — future: individual lessons) ────────────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id",
                foreignKey = @ForeignKey(name = "fk_lessons_group"))
    private Group group;

    // ─── Scheduling ───────────────────────────────────────────────────────
    @Column(name = "lesson_date", nullable = false, columnDefinition = "DATE")
    private LocalDate lessonDate;

    @Column(name = "start_datetime", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant startDatetime;

    @Column(name = "end_datetime", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant endDatetime;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "status", nullable = false, columnDefinition = "lesson_status")
    private LessonStatus status = LessonStatus.SCHEDULED;

    // ─── Cancellation metadata ────────────────────────────────────────────
    @Column(name = "is_holiday", nullable = false)
    private boolean isHoliday = false;

    @Column(name = "holiday_animation_key", length = 100)
    private String holidayAnimationKey;

    @Column(name = "cancellation_reason")
    private String cancellationReason;

    // ─── Notes & traceability ──────────────────────────────────────────────
    @Column(name = "notes")
    private String notes;

    /** References the GroupSchedule row this lesson was generated from. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_from_schedule_id",
                foreignKey = @ForeignKey(name = "fk_lessons_schedule"))
    private GroupSchedule createdFromSchedule;
}
