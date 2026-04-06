package uz.mentr.api.payment.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Getter
@Builder
public class PaymentDetailResponse {
    private final String id;
    private final String studentId;
    private final String studentFullName;
    private final String studentPhone;
    private final String groupId;
    private final String groupName;
    private final LocalDate billingMonth;
    private final BigDecimal expectedAmount;
    private final BigDecimal paidAmount;
    private final BigDecimal outstandingAmount;
    private final LocalDate dueDate;
    private final String status;
    private final Instant createdAt;
    private final Instant updatedAt;
    private final List<PaymentTransactionResponse> transactions;
}
