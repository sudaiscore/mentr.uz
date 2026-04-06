package uz.mentr.api.homework.dto;

import lombok.Data;

import java.util.List;
import java.util.UUID;

/**
 * Student submission request.
 * <p>
 * {@code fileIds} may be empty — a student can submit without files
 * (e.g. verbal homework, or to indicate completion without a file).
 * If provided, existing submission files are fully replaced.
 */
@Data
public class HomeworkSubmissionRequest {
    /** IDs of already-uploaded files. May be empty. */
    private List<UUID> fileIds;
}
