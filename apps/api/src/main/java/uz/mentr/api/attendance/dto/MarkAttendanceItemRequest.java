package uz.mentr.api.attendance.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import uz.mentr.api.attendance.AttendanceStatus;

import java.util.UUID;

@Data
public class MarkAttendanceItemRequest {

    @NotNull(message = "studentId is required")
    private UUID studentId;

    @NotNull(message = "status is required")
    private AttendanceStatus status;

    private String notes;
}
