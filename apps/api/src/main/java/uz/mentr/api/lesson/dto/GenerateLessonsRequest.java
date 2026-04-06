package uz.mentr.api.lesson.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import uz.mentr.api.lesson.LessonStatus;

import java.time.LocalDate;
import java.util.UUID;

@Data
public class GenerateLessonsRequest {

    @NotNull(message = "groupId is required")
    private UUID groupId;

    @NotNull(message = "fromDate is required")
    private LocalDate fromDate;

    @NotNull(message = "toDate is required")
    private LocalDate toDate;
}
