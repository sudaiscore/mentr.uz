package uz.mentr.api.attendance.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * Group attendance summary response.
 * One row per lesson with per-status counts and attendance percentage.
 * Only lessons that have a lesson_date are included.
 */
@Data
@Builder
public class GroupAttendanceSummaryResponse {
    private String groupId;
    private String groupName;
    private int activeStudentCount;
    private List<LessonSummaryRow> lessons;

    @Data
    @Builder
    public static class LessonSummaryRow {
        private String lessonId;
        private LocalDate lessonDate;
        private Instant startDatetime;
        private String lessonStatus;
        private int presentCount;
        private int absentCount;
        private int lateCount;
        private int excusedCount;
        private int notMarkedCount;
        private int totalStudents;
        /** (present + late) / totalStudents × 100, or 0 if no students. */
        private double attendancePercent;
    }
}
