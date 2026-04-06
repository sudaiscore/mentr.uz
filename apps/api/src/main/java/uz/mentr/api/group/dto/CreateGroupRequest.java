package uz.mentr.api.group.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;
import uz.mentr.api.group.PaymentDueType;

import java.math.BigDecimal;
import java.util.List;

@Data
public class CreateGroupRequest {

    @NotBlank(message = "Group name is required")
    @Size(max = 255)
    private String name;

    @NotNull(message = "Monthly fee is required")
    @DecimalMin(value = "0.01", message = "Monthly fee must be greater than 0")
    private BigDecimal monthlyFee;

    @NotNull(message = "Payment due type is required")
    private PaymentDueType paymentDueType;

    @Min(value = 1, message = "Lesson duration must be > 0 minutes")
    private int lessonDurationMinutes = 120;

    @Size(max = 2000)
    private String notes;

    @NotEmpty(message = "At least one schedule slot is required")
    @Valid
    private List<GroupScheduleRequest> schedules;
}
