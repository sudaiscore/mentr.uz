package uz.mentr.api.homework;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A student's submission for a homework assignment.
 * Maps to {@code homework_submissions}.
 *
 * <p>Unique per (homework_id, student_id) — upserted on re-submission.
 * teacher_id denormalized for efficient tenant-scoped queries.
 *
 * <p><strong>Status transitions:</strong>
 * <pre>
 *   [no row]  →  SUBMITTED  →  REVIEWED
 *                           →  RETURNED  →  SUBMITTED (re-submission)
 * </pre>
 */
@Entity
@Table(
    name = "homework_submissions",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_hw_sub_unique",
        columnNames = {"homework_id", "student_id"}
    ),
    indexes = {
        @Index(name = "idx_hw_sub_teacher_id",  columnList = "teacher_id"),
        @Index(name = "idx_hw_sub_homework_id", columnList = "homework_id"),
        @Index(name = "idx_hw_sub_student_id",  columnList = "student_id"),
        @Index(name = "idx_hw_sub_status",      columnList = "status")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"homework", "teacher", "student", "submissionFiles"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class HomeworkSubmission extends BaseEntityWithId {

    /** Denormalized tenant owner for efficient teacher-scoped queries. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_hw_sub_teacher"))
    private TeacherProfile teacher;

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "homework_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_hw_sub_homework"))
    private Homework homework;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_hw_sub_student"))
    private StudentProfile student;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "status", nullable = false, columnDefinition = "homework_status")
    private HomeworkStatus status = HomeworkStatus.SUBMITTED;

    @Column(name = "submitted_at", nullable = false, columnDefinition = "TIMESTAMPTZ")
    private Instant submittedAt;

    @Column(name = "score", precision = 10, scale = 2)
    private BigDecimal score;

    @Column(name = "teacher_comment")
    private String teacherComment;

    @Column(name = "reviewed_at", columnDefinition = "TIMESTAMPTZ")
    private Instant reviewedAt;

    /** Audit: which user (teacher) performed the review. Stored as UUID. */
    @Column(name = "reviewed_by_user_id")
    private UUID reviewedByUserId;

    @OneToMany(mappedBy = "submission", cascade = CascadeType.ALL,
               fetch = FetchType.LAZY, orphanRemoval = true)
    private List<HomeworkSubmissionFile> submissionFiles = new ArrayList<>();

    @PrePersist
    protected void onPersist() {
        super.onCreate();
        if (submittedAt == null) submittedAt = Instant.now();
    }

    /** Mark as reviewed by a teacher user. */
    public void markReviewed(HomeworkStatus status, BigDecimal score,
                              String comment, UUID reviewerUserId) {
        this.status = status;
        this.score = score;
        this.teacherComment = comment;
        this.reviewedAt = Instant.now();
        this.reviewedByUserId = reviewerUserId;
    }

    /** Re-submission: refresh submittedAt and reset status. */
    public void markResubmitted() {
        this.status = HomeworkStatus.SUBMITTED;
        this.submittedAt = Instant.now();
        this.reviewedAt = null;
        this.reviewedByUserId = null;
    }
}
