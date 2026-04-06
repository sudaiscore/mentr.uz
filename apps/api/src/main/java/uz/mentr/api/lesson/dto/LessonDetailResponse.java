package uz.mentr.api.lesson.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;

/** Full lesson detail for GET /lessons/{id}. */
@Data
@Builder
public class LessonDetailResponse {
    private String id;
    private String groupId;
    private String groupName;
    private LocalDate lessonDate;
    private Instant startDatetime;
    private Instant endDatetime;
    private String status;
    private boolean isHoliday;
    private String holidayAnimationKey;
    private String cancellationReason;
    private String notes;
    private String createdFromScheduleId;
    private Instant createdAt;
    private Instant updatedAt;
}
