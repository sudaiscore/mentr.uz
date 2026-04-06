package uz.mentr.api.attendance.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import uz.mentr.api.attendance.AttendanceStatus;

@Data
public class UpdateAttendanceRequest {

    @NotNull(message = "status is required")
    private AttendanceStatus status;

    private String notes;
}
