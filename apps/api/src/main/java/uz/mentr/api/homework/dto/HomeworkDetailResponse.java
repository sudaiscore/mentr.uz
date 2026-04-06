package uz.mentr.api.homework.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Full homework detail including attachments and all submissions. */
@Data
@Builder
public class HomeworkDetailResponse {
    private String id;
    private String title;
    private String description;
    private LocalDate assignedDate;
    private String groupId;
    private String groupName;
    private String studentId;
    private String studentFullName;
    private String lessonId;
    private Instant createdAt;
    private Instant updatedAt;
    /** File IDs of teacher-provided attachments. */
    private List<UUID> attachmentFileIds;
    private int submissionCount;
    private List<HomeworkSubmissionResponse> submissions;
}
