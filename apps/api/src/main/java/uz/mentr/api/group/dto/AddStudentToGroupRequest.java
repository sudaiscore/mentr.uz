package uz.mentr.api.group.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.util.UUID;

@Data
public class AddStudentToGroupRequest {

    @NotNull(message = "studentId is required")
    private UUID studentId;

    /** If set, overrides the group's monthly_fee for this student. */
    @DecimalMin(value = "0.01", message = "Custom fee must be > 0")
    private BigDecimal customMonthlyFee;
}
