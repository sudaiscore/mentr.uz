package uz.mentr.api.test.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class TestResultItemRequest {

    @NotNull(message = "studentId is required")
    private UUID studentId;

    /** Raw score. Recommended for gradingType=SCORE tests. */
    private BigDecimal score;

    /** Percentage value (0–100). Recommended for gradingType=PERCENT tests. */
    private BigDecimal percentValue;

    private String teacherComment;
}
