package uz.mentr.api.test;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.response.ApiResponse;
import uz.mentr.api.test.dto.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tests")
@RequiredArgsConstructor
public class TestController {

    private final TestService testService;

    @GetMapping
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<TestPageResponse>> list(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @RequestParam(required = false) UUID groupId,
            @RequestParam(required = false) UUID studentId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                testService.list(principal, groupId, studentId, page, size)));
    }

    @PostMapping
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<TestDetailResponse>> create(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody CreateTestRequest request
    ) {
        TestDetailResponse response = testService.create(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response, "Test created"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<TestDetailResponse>> get(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(testService.get(principal, id)));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<TestDetailResponse>> update(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateTestRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                testService.update(principal.userId(), id, request), "Test updated"));
    }

    @PostMapping("/{id}/results")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<List<TestResultResponse>>> enterResults(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody EnterTestResultsRequest request
    ) {
        List<TestResultResponse> response = testService.enterResults(principal.userId(), id, request);
        return ResponseEntity.ok(ApiResponse.ok(response,
                response.size() + " results saved and ranked"));
    }

    @GetMapping("/{id}/ranking")
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<List<TestRankingItemResponse>>> getRanking(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(testService.getRanking(principal, id)));
    }
}
