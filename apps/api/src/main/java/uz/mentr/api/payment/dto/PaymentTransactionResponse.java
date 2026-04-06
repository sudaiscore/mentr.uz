package uz.mentr.api.payment.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder
public class PaymentTransactionResponse {
    private final String id;
    private final BigDecimal amount;
    private final String method;
    private final String transactionReference;
    private final String notes;
    private final String paidByUserId;
    private final String receivedByUserId;
    private final Instant paidAt;
    private final Instant createdAt;
}
