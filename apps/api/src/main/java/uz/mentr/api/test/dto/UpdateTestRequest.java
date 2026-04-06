package uz.mentr.api.test.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.Data;
import uz.mentr.api.test.GradingType;
import uz.mentr.api.test.TestMode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Partial update for a test.
 * Assignment target (group ↔ student) cannot be changed after creation.
 * All fields are optional — null means "leave unchanged".
 */
@Data
public class UpdateTestRequest {

    @Size(max = 255)
    private String title;

    private LocalDate testDate;

    private TestMode mode;

    private GradingType gradingType;

    @DecimalMin(value = "0.01", message = "maxScore must be greater than 0")
    private BigDecimal maxScore;

    @Size(max = 3000)
    private String notes;
}
