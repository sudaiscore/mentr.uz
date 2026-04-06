package uz.mentr.api.group.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Data;

import java.time.LocalTime;

@Data
@Builder
public class GroupScheduleResponse {
    private String id;
    private int weekday;
    private String weekdayName;  // e.g. "Monday"
    @JsonFormat(pattern = "HH:mm") private LocalTime startTime;
    @JsonFormat(pattern = "HH:mm") private LocalTime endTime;
    private boolean active;
}
