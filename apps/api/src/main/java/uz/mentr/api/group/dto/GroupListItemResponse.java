package uz.mentr.api.group.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

/** Compact group row for list responses. */
@Data
@Builder
public class GroupListItemResponse {
    private String id;
    private String name;
    private String status;
    private BigDecimal monthlyFee;
    private String paymentDueType;
    private int lessonDurationMinutes;
    private long activeStudentCount;
    private Instant createdAt;
}
