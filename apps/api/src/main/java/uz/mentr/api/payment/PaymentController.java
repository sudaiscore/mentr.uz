package uz.mentr.api.payment;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.response.ApiResponse;
import uz.mentr.api.payment.dto.*;

import java.time.LocalDate;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<PaymentPageResponse>> list(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate month,
            @RequestParam(required = false) UUID groupId,
            @RequestParam(required = false) UUID studentId,
            @RequestParam(required = false) PaymentStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                paymentService.list(principal, month, groupId, studentId, status, page, size)
        ));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<PaymentDetailResponse>> get(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(paymentService.get(principal, id)));
    }

    @PostMapping("/generate")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<GenerateMonthlyPaymentsResponse>> generate(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody GenerateMonthlyPaymentsRequest request
    ) {
        GenerateMonthlyPaymentsResponse response = paymentService.generate(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(response, "Monthly payments generated"));
    }

    @PostMapping("/{id}/manual-transaction")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<PaymentDetailResponse>> addManualTransaction(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody CreateManualPaymentRequest request
    ) {
        PaymentDetailResponse response = paymentService.addManualTransaction(principal.userId(), id, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(response, "Payment transaction added"));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<PaymentDetailResponse>> cancel(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                paymentService.cancel(principal.userId(), id),
                "Payment cancelled"
        ));
    }
}
