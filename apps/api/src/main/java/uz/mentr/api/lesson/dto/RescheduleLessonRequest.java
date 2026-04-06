package uz.mentr.api.lesson.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.Instant;

@Data
public class RescheduleLessonRequest {

    @NotNull(message = "startDatetime is required")
    private Instant startDatetime;

    @NotNull(message = "endDatetime is required")
    private Instant endDatetime;

    private String reason;
}
