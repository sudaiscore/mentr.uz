package uz.mentr.api.attendance.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;

/** One entry in a student's attendance history. */
@Data
@Builder
public class StudentAttendanceHistoryItem {
    private String attendanceId;
    private String lessonId;
    private LocalDate lessonDate;
    private Instant startDatetime;
    private String groupId;
    private String groupName;
    private String status;
    private String notes;
    private Instant markedAt;
}
