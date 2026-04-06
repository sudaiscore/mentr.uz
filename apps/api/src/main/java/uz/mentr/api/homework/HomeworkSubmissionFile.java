package uz.mentr.api.homework;

import jakarta.persistence.*;
import lombok.*;
import uz.mentr.api.common.entity.BaseEntityWithId;

import java.util.UUID;

/**
 * A file attached to a student's homework submission.
 * Maps to {@code homework_submission_files}.
 * fileId references uploaded_files.id at the DB level.
 */
@Entity
@Table(
    name = "homework_submission_files",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_hw_sub_file",
        columnNames = {"submission_id", "file_id"}
    ),
    indexes = @Index(name = "idx_hw_sub_file_sub", columnList = "submission_id")
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = "submission")
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class HomeworkSubmissionFile extends BaseEntityWithId {

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "submission_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_hw_sub_file_submission"))
    private HomeworkSubmission submission;

    @EqualsAndHashCode.Include
    @Column(name = "file_id", nullable = false)
    private UUID fileId;
}
