package uz.mentr.api.lesson.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CancelLessonRequest {

    @NotBlank(message = "Cancellation reason is required")
    private String reason;

    private boolean isHoliday = false;

    /** Optional animation key for holiday cancellation UI (e.g. "navruz", "newyear"). */
    private String holidayAnimationKey;
}
