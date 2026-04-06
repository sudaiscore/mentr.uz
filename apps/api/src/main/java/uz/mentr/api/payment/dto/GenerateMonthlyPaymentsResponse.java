package uz.mentr.api.payment.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDate;

@Getter
@Builder
public class GenerateMonthlyPaymentsResponse {
    private final LocalDate billingMonth;
    private final int created;
    private final int skipped;
}
