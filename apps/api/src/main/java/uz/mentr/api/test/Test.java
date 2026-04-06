package uz.mentr.api.test;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.JdbcType;
import org.hibernate.dialect.PostgreSQLEnumJdbcType;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.group.Group;
import uz.mentr.api.user.profile.StudentProfile;
import uz.mentr.api.user.profile.TeacherProfile;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A test assigned to a group or individual student.
 * Maps to the {@code tests} table.
 *
 * <p><strong>Assignment target:</strong> exactly one of {@link #group} or
 * {@link #student} is non-null. Enforced by DB CHECK constraint and
 * validated at the service layer before save.
 *
 * <p><strong>Ranking:</strong> stored in {@link TestResult#rankInGroup}.
 * Recomputed on every {@code POST /tests/{id}/results} call using
 * DENSE ranking on the effective score (percent_value preferred, else score).
 */
@Entity
@Table(
    name = "tests",
    indexes = {
        @Index(name = "idx_tests_teacher_id", columnList = "teacher_id"),
        @Index(name = "idx_tests_group_id",   columnList = "group_id"),
        @Index(name = "idx_tests_student_id", columnList = "student_id"),
        @Index(name = "idx_tests_test_date",  columnList = "test_date")
    }
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"teacher", "group", "student", "results"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class Test extends BaseEntityWithId {

    // ─── Tenant ───────────────────────────────────────────────────────────
    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "teacher_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_tests_teacher"))
    private TeacherProfile teacher;

    // ─── Assignment target (exactly one non-null) ─────────────────────────
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "group_id", foreignKey = @ForeignKey(name = "fk_tests_group"))
    private Group group;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", foreignKey = @ForeignKey(name = "fk_tests_student"))
    private StudentProfile student;

    // ─── Test metadata ────────────────────────────────────────────────────
    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "test_date", nullable = false, columnDefinition = "DATE")
    private LocalDate testDate;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "mode", nullable = false, columnDefinition = "test_mode")
    private TestMode mode;

    @Enumerated(EnumType.STRING)
    @JdbcType(PostgreSQLEnumJdbcType.class)
    @Column(name = "grading_type", nullable = false, columnDefinition = "grading_type")
    private GradingType gradingType;

    @Column(name = "max_score", nullable = false, precision = 10, scale = 2)
    private BigDecimal maxScore;

    @Column(name = "notes")
    private String notes;

    /** Audit: creator user ID. Stored as UUID, not a JPA relation. */
    @Column(name = "created_by_user_id", nullable = false)
    private UUID createdByUserId;

    // ─── Results collection ───────────────────────────────────────────────
    @OneToMany(mappedBy = "test", cascade = CascadeType.ALL,
               fetch = FetchType.LAZY, orphanRemoval = true)
    private List<TestResult> results = new ArrayList<>();

    // ─── Helpers ──────────────────────────────────────────────────────────
    public boolean isGroupTest()      { return group   != null; }
    public boolean isIndividualTest() { return student != null; }
}
