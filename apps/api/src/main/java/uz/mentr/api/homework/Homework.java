package uz.mentr.api.homework;

import jakarta.persistence.*;
import lombok.*;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.group.Group;
import uz.mentr.api.lesson.Lesson;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A homework assignment created by a teacher.
 * Maps to the {@code homework} table.
 *
 * <p><strong>Assignment target:</strong> exactly one of {@link #group} or
 * {@link #student} is non-null. Enforced by DB CHECK constraint and
 * validated at the service layer before save.
 *
 * <p><strong>Lifecycle:</strong> homework itself has no status field.
 * Status is tracked per-student via {@link HomeworkSubmission}.
 * A student with no submission row is implicitly in the ASSIGNED state.
 *
 * <p><strong>No deadline in MVP.</strong> {@code assignedDate} is the date
 * the homework was created/assigned; a due-date field will be added later.
 */
@Entity
@Table(
    name = "homework",
    indexes = {
        @Index(name = "idx_homework_teacher_id",    columnList = "teacher_id"),
        @Index(name = "idx_homework_group_id",      columnList = "group_id"),
        @Index(name = "idx_homework_student_id",    columnList = "student_id"),
        @Index(name = "idx_homework_assigned_date", columnList = "assigned_date")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"teacher", "group", "student", "lesson", "attachments", "submissions"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class Homework extends BaseEntityWithId {

    // ─── Tenant ───────────────────────────────────────────────────────────
    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_homework_teacher"))
    private TeacherProfile teacher;

    // ─── Assignment target (exactly one non-null) ─────────────────────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", foreignKey = @ForeignKey(name = "fk_homework_group"))
    private Group group;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", foreignKey = @ForeignKey(name = "fk_homework_student"))
    private StudentProfile student;

    // ─── Optional lesson link ─────────────────────────────────────────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lesson_id", foreignKey = @ForeignKey(name = "fk_homework_lesson"))
    private Lesson lesson;

    // ─── Content ──────────────────────────────────────────────────────────
    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "description")
    private String description;

    @Column(name = "assigned_date", nullable = false, columnDefinition = "DATE")
    private LocalDate assignedDate;

    /** User who created this homework (audit). Stored as UUID, not a JPA relation. */
    @Column(name = "created_by_user_id", nullable = false)
    private UUID createdByUserId;

    // ─── Relations ────────────────────────────────────────────────────────
    @OneToMany(mappedBy = "homework", cascade = CascadeType.ALL,
               fetch = FetchType.LAZY, orphanRemoval = true)
    private List<HomeworkAttachment> attachments = new ArrayList<>();

    @OneToMany(mappedBy = "homework", cascade = CascadeType.ALL,
               fetch = FetchType.LAZY, orphanRemoval = true)
    private List<HomeworkSubmission> submissions = new ArrayList<>();

    // ─── Helpers ──────────────────────────────────────────────────────────

    public boolean isGroupAssignment()   { return group != null; }
    public boolean isStudentAssignment() { return student != null; }
}
