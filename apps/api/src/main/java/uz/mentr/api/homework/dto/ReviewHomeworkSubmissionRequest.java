package uz.mentr.api.homework.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import uz.mentr.api.homework.HomeworkStatus;

import java.math.BigDecimal;

@Data
public class ReviewHomeworkSubmissionRequest {

    /** Must be REVIEWED or RETURNED. ASSIGNED/SUBMITTED are not valid review outcomes. */
    @NotNull(message = "status is required")
    private HomeworkStatus status;

    private BigDecimal score;

    private String teacherComment;
}
