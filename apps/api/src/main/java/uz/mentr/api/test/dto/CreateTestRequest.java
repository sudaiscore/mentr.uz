package uz.mentr.api.test.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Data
public class CreateTestRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 255)
    private String title;

    @NotNull(message = "testDate is required")
    private LocalDate testDate;

    @NotNull(message = "mode is required (ONLINE or OFFLINE)")
    private uz.mentr.api.test.TestMode mode;

    @NotNull(message = "gradingType is required (SCORE or PERCENT)")
    private uz.mentr.api.test.GradingType gradingType;

    @NotNull(message = "maxScore is required")
    @DecimalMin(value = "0.01", message = "maxScore must be greater than 0")
    private BigDecimal maxScore;

    @Size(max = 3000)
    private String notes;

    /** Group target — mutually exclusive with studentId. */
    private UUID groupId;

    /** Individual student target — mutually exclusive with groupId. */
    private UUID studentId;
}
