package uz.mentr.api.homework.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
public class CreateHomeworkRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 255)
    private String title;

    @Size(max = 5000)
    private String description;

    /** Group target — mutually exclusive with studentId. */
    private UUID groupId;

    /** Individual student target — mutually exclusive with groupId. */
    private UUID studentId;

    /** Optional lesson link for context/traceability. */
    private UUID lessonId;

    /**
     * IDs of already-uploaded files to attach.
     * May be null or empty (homework without file attachments is valid).
     */
    private List<UUID> attachmentFileIds;

    /** Defaults to today if not provided. */
    private LocalDate assignedDate;
}
