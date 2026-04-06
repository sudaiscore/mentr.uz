package uz.mentr.api.attendance;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.lesson.Lesson;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.time.Instant;

/**
 * Attendance record for one student at one lesson.
 * Maps to {@code attendance_records}.
 *
 * <p><strong>Unmарked = no row.</strong> A missing record means the
 * teacher has not yet marked this student, NOT that they are absent.
 *
 * <p><strong>Tenant invariant:</strong> always scope queries by {@code teacher.id}.
 *
 * <p><strong>Future use:</strong> analytics and risk-flagging modules
 * will aggregate over this table. The {@code teacher_id} denormalization
 * makes tenant-scoped aggregates index-friendly without joining through lessons.
 */
@Entity
@Table(
    name = "attendance_records",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_attendance_lesson_student",
        columnNames = {"lesson_id", "student_id"}
    ),
    indexes = {
        @Index(name = "idx_attendance_teacher_id",    columnList = "teacher_id"),
        @Index(name = "idx_attendance_lesson_id",     columnList = "lesson_id"),
        @Index(name = "idx_attendance_student_id",    columnList = "student_id"),
        @Index(name = "idx_attendance_lesson_status", columnList = "lesson_id, status")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"teacher", "lesson", "student"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class AttendanceRecord extends BaseEntityWithId {

    // ─── Tenant ───────────────────────────────────────────────────────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_attendance_teacher"))
    private TeacherProfile teacher;

    // ─── References ───────────────────────────────────────────────────────
    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lesson_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_attendance_lesson"))
    private Lesson lesson;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_attendance_student"))
    private StudentProfile student;

    // ─── Attendance data ──────────────────────────────────────────────────
    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "status", nullable = false, columnDefinition = "attendance_status")
    private AttendanceStatus status;

    @Column(name = "notes")
    private String notes;

    /** When the teacher last explicitly marked this student's attendance. */
    @Column(name = "marked_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant markedAt;

    @PrePersist
    protected void onPersist() {
        super.onCreate();
        if (this.markedAt == null) {
            this.markedAt = Instant.now();
        }
    }

    /** Refresh markedAt on every update to track when the teacher last acted. */
    public void updateStatus(AttendanceStatus status, String notes) {
        this.status = status;
        this.notes = notes;
        this.markedAt = Instant.now();
    }
}
