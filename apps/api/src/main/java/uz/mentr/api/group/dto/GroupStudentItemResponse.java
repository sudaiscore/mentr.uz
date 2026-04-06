package uz.mentr.api.group.dto;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;

@Data
@Builder
public class GroupStudentItemResponse {
    private String membershipId;
    private String studentId;
    private String firstName;
    private String lastName;
    private String fullName;
    /** Effective monthly fee: customMonthlyFee if set, otherwise group.monthlyFee. */
    private BigDecimal effectiveMonthlyFee;
    private BigDecimal customMonthlyFee;
    private Instant joinedAt;
    private String status;
}
