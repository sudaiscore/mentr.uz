package uz.mentr.api.lesson.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;

/** Compact lesson row for paginated list. */
@Data
@Builder
public class LessonListItemResponse {
    private String id;
    private String groupId;
    private String groupName;
    private LocalDate lessonDate;
    private Instant startDatetime;
    private Instant endDatetime;
    private String status;
    private boolean isHoliday;
}
