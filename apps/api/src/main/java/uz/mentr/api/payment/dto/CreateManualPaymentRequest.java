package uz.mentr.api.payment.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import uz.mentr.api.payment.PaymentMethod;

import java.math.BigDecimal;

@Getter
@Setter
public class CreateManualPaymentRequest {

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    private BigDecimal amount;

    @NotNull(message = "Method is required")
    private PaymentMethod method;

    private String transactionReference;
    private String notes;
}
