package uz.mentr.api.group.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.Data;
import uz.mentr.api.group.GroupStatus;
import uz.mentr.api.group.PaymentDueType;

import java.math.BigDecimal;
import java.util.List;

/**
 * Partial update for a group.
 * All fields optional — only non-null values are applied.
 * <p>
 * If {@code schedules} is provided, it FULLY REPLACES the existing schedule rows.
 * Pass null to leave schedules unchanged.
 */
@Data
public class UpdateGroupRequest {

    @Size(max = 255)
    private String name;

    @DecimalMin(value = "0.01", message = "Monthly fee must be > 0")
    private BigDecimal monthlyFee;

    private PaymentDueType paymentDueType;

    @Min(value = 1)
    private Integer lessonDurationMinutes;

    private GroupStatus status;

    @Size(max = 2000)
    private String notes;

    /**
     * If provided, fully replaces all schedule rows for this group.
     * Each entry is validated. Pass null to skip schedule update.
     */
    @Valid
    private List<GroupScheduleRequest> schedules;
}
