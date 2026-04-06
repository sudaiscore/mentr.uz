package uz.mentr.api.attendance.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Full lesson attendance view.
 * Includes ALL active group students — those without a record have status=null.
 */
@Data
@Builder
public class LessonAttendanceResponse {
    private String lessonId;
    private LocalDate lessonDate;
    private Instant startDatetime;
    private String groupId;
    private String groupName;
    private int totalStudents;
    private int markedCount;
    private List<AttendanceItemResponse> students;
}
