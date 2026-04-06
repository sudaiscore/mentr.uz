package uz.mentr.api.group.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class GroupScheduleRequest {

    @Min(value = 1, message = "Weekday must be 1 (Monday) to 7 (Sunday)")
    @Max(value = 7, message = "Weekday must be 1 (Monday) to 7 (Sunday)")
    private int weekday;

    @NotNull(message = "Start time is required")
    @JsonFormat(pattern = "HH:mm")
    private java.time.LocalTime startTime;

    @NotNull(message = "End time is required")
    @JsonFormat(pattern = "HH:mm")
    private java.time.LocalTime endTime;
}
