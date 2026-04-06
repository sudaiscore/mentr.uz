package uz.mentr.api.group.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Full group detail including schedules and active student roster. */
@Data
@Builder
public class GroupDetailResponse {
    private String id;
    private String name;
    private String status;
    private BigDecimal monthlyFee;
    private String paymentDueType;
    private int lessonDurationMinutes;
    private String notes;
    private Instant createdAt;
    private Instant updatedAt;
    private List<GroupScheduleResponse> schedules;
    private List<GroupStudentItemResponse> activeStudents;
}
