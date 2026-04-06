package uz.mentr.api.payment.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
public class GenerateMonthlyPaymentsRequest {

    @NotNull(message = "Billing month is required")
    private LocalDate billingMonth;
}
