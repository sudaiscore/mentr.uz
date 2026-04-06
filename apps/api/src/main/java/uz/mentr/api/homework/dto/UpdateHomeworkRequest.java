package uz.mentr.api.homework.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
import java.util.UUID;

/**
 * Partial update for a homework assignment.
 * Ownership (group ↔ student) cannot be changed after creation.
 * <p>
 * If {@code attachmentFileIds} is non-null, it FULLY REPLACES existing attachments.
 * Pass null to leave attachments unchanged.
 */
@Data
public class UpdateHomeworkRequest {

    @Size(max = 255)
    private String title;

    @Size(max = 5000)
    private String description;

    /**
     * Full replacement of attachment file IDs.
     * If null → attachments unchanged.
     * If empty list → all attachments removed.
     */
    private List<UUID> attachmentFileIds;

    /**
     * Optional: update the lesson this homework is linked to.
     * If null → lesson link unchanged.
     * Validation rules (applied in HomeworkServiceImpl):
     * <ul>
     *   <li>Lesson must exist and belong to this teacher tenant.</li>
     *   <li>For group homework: if the lesson has a group, it must match homework.group_id.</li>
     *   <li>For individual homework: lesson must belong to the teacher — no group constraint.</li>
     * </ul>
     */
    private UUID lessonId;
}
