package uz.mentr.api.homework.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
public class HomeworkSubmissionResponse {
    private String id;
    private String studentId;
    private String studentFirstName;
    private String studentLastName;
    private String status;
    private BigDecimal score;
    private String teacherComment;
    private Instant submittedAt;
    private Instant reviewedAt;
    /** File IDs attached by the student. */
    private List<UUID> fileIds;
}
