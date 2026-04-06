package uz.mentr.api.lesson.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;

/**
 * Minimal lesson item for calendar view.
 * Returned as a flat list (no pagination) scoped to a date range.
 */
@Data
@Builder
public class LessonCalendarItemResponse {
    private String id;
    private String groupId;
    private String groupName;
    private LocalDate lessonDate;
    /** Day-of-week: 1=Monday … 7=Sunday */
    private int weekday;
    private Instant startDatetime;
    private Instant endDatetime;
    private String status;
    private boolean isHoliday;
    private String holidayAnimationKey;
}
