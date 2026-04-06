package uz.mentr.api.payment;

import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.payment.dto.*;

import java.time.LocalDate;
import java.util.UUID;

public interface PaymentService {

    PaymentPageResponse list(
            AuthenticatedPrincipal principal,
            LocalDate month,
            UUID groupId,
            UUID studentId,
            PaymentStatus status,
            int page,
            int size
    );

    PaymentDetailResponse get(AuthenticatedPrincipal principal, UUID paymentId);

    GenerateMonthlyPaymentsResponse generate(UUID userId, GenerateMonthlyPaymentsRequest request);

    PaymentDetailResponse addManualTransaction(UUID userId, UUID paymentId, CreateManualPaymentRequest request);

    PaymentDetailResponse cancel(UUID userId, UUID paymentId);
}
