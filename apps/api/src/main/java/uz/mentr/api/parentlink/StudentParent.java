package uz.mentr.api.parentlink;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import uz.mentr.api.common.entity.BaseEntityWithId;
import uz.mentr.api.user.profile.ParentProfile;
import uz.mentr.api.user.profile.StudentProfile;

/**
 * Canonical parent-child relationship backed by {@code student_parents}.
 */
@Entity
@Table(
    name = "student_parents",
    indexes = {
        @Index(name = "idx_student_parents_parent_id", columnList = "parent_id"),
        @Index(name = "idx_student_parents_student_id", columnList = "student_id")
    },
    uniqueConstraints = @UniqueConstraint(
        name = "uq_student_parents_parent_student",
        columnNames = {"parent_id", "student_id"}
    )
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = {"student", "parent"})
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class StudentParent extends BaseEntityWithId {

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "student_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_student_parents_student")
    )
    private StudentProfile student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "parent_id",
        nullable = false,
        foreignKey = @ForeignKey(name = "fk_student_parents_parent")
    )
    private ParentProfile parent;
}
