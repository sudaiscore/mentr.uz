package uz.mentr.api.attendance.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

/** One attendance record row. */
@Data
@Builder
public class AttendanceItemResponse {
    private String id;
    private String studentId;
    private String firstName;
    private String lastName;
    private String fullName;
    /** Null if not yet marked (absence of record = not marked). */
    private String status;
    private String notes;
    private Instant markedAt;
}
