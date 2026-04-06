package uz.mentr.api.homework;

import jakarta.persistence.*;
import lombok.*;
import uz.mentr.api.common.entity.BaseEntityWithId;

import java.util.UUID;

/**
 * A file attached to a homework assignment (by the teacher).
 * Maps to {@code homework_attachments}.
 * file_id references uploaded_files.id at the DB level.
 */
@Entity
@Table(
    name = "homework_attachments",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_hw_attach",
        columnNames = {"homework_id", "file_id"}
    ),
    indexes = @Index(name = "idx_hw_attach_homework", columnList = "homework_id")
)
@Getter
@Setter
@NoArgsConstructor
@ToString(exclude = "homework")
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
public class HomeworkAttachment extends BaseEntityWithId {

    @EqualsAndHashCode.Include
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "homework_id", nullable = false,
                foreignKey = @ForeignKey(name = "fk_hw_attach_homework"))
    private Homework homework;

    /**
     * FK → uploaded_files.id. Stored as plain UUID to avoid coupling to
     * the UploadedFile entity during early stages of the upload module.
     * Service validates existence via {@link uz.mentr.api.upload.UploadedFileRepository#countByIdIn}.
     */
    @EqualsAndHashCode.Include
    @Column(name = "file_id", nullable = false)
    private UUID fileId;
}
