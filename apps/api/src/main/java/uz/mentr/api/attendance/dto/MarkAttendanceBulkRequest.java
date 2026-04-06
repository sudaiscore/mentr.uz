package uz.mentr.api.attendance.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

@Data
public class MarkAttendanceBulkRequest {

    @NotEmpty(message = "At least one attendance item is required")
    @Valid
    private List<MarkAttendanceItemRequest> items;
}
