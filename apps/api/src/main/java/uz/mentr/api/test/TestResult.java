package uz.mentr.api.test;

import jakarta.persistence.*;
import lombok.*;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.math.BigDecimal;

/**
 * One student's result for a test.
 * Maps to {@code test_results}, with UNIQUE constraint on (test_id, student_id).
 *
 * <p><strong>Ranking:</strong> {@link #rankInGroup} is computed using DENSE
 * ranking after each bulk result entry. A null rank means ranking has not been
 * computed yet (e.g. result inserted directly or for individual tests).
 *
 * <p><strong>Effective score</strong> (used for ranking):
 * {@code percent_value} is preferred over {@code score}. If neither is set,
 * the student ranks last (zero effective score).
 *
 * <p><strong>Tenant invariant:</strong> always scope queries by {@code teacher.id}.
 */
@Entity
@Table(
    name = "test_results",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_tr_test_student",
        columnNames = {"test_id", "student_id"}
    ),
    indexes = {
        @Index(name = "idx_tr_teacher_id", columnList = "teacher_id"),
        @Index(name = "idx_tr_test_id",    columnList = "test_id"),
        @Index(name = "idx_tr_student_id", columnList = "student_id"),
        @Index(name = "idx_tr_rank",       columnList = "test_id, rank_in_group")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"teacher", "test", "student"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class TestResult extends BaseEntityWithId {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_tr_teacher"))
    private TeacherProfile teacher;

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "test_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_tr_test"))
    private Test test;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_tr_student"))
    private StudentProfile student;

    @Column(name = "score", precision = 10, scale = 2)
    private BigDecimal score;

    @Column(name = "percent_value", precision = 5, scale = 2)
    private BigDecimal percentValue;

    /**
     * DENSE rank within the group for this test.
     * Null for individual tests (no ranking context).
     * Recomputed by {@code TestServiceImpl.recomputeRanks} after every bulk entry.
     */
    @Column(name = "rank_in_group")
    private Integer rankInGroup;

    @Column(name = "teacher_comment")
    private String teacherComment;

    // ─── Helpers ──────────────────────────────────────────────────────────

    /**
     * Effective score for ranking: percent_value preferred, then score, then 0.
     * Consistent with the DENSE ranking algorithm in TestServiceImpl.
     */
    public double effectiveScore() {
        if (percentValue != null) return percentValue.doubleValue();
        if (score        != null) return score.doubleValue();
        return 0.0;
    }
}
