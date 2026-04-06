package uz.mentr.api.homework;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.response.ApiResponse;
import uz.mentr.api.homework.dto.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/homework")
@RequiredArgsConstructor
public class HomeworkController {

    private final HomeworkService homeworkService;

    @GetMapping
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<HomeworkPageResponse>> list(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @RequestParam(required = false) UUID groupId,
            @RequestParam(required = false) UUID studentId,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                homeworkService.list(principal, groupId, studentId, page, size)));
    }

    @PostMapping
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<HomeworkDetailResponse>> create(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody CreateHomeworkRequest request
    ) {
        HomeworkDetailResponse response = homeworkService.create(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response, "Homework created"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<HomeworkDetailResponse>> get(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(homeworkService.get(principal, id)));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<HomeworkDetailResponse>> update(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateHomeworkRequest request
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                homeworkService.update(principal.userId(), id, request), "Homework updated"));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<Void>> delete(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id
    ) {
        homeworkService.delete(principal.userId(), id);
        return ResponseEntity.ok(ApiResponse.ok(null, "Homework deleted"));
    }

    @PatchMapping("/submissions/{submissionId}/review")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<HomeworkSubmissionResponse>> review(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID submissionId,
            @Valid @RequestBody ReviewHomeworkSubmissionRequest request
    ) {
        HomeworkSubmissionResponse response =
                homeworkService.review(principal.userId(), submissionId, request);
        return ResponseEntity.ok(ApiResponse.ok(response, "Submission reviewed"));
    }

    @PostMapping("/{id}/submissions")
    @PreAuthorize("hasRole('STUDENT')")
    public ResponseEntity<ApiResponse<HomeworkSubmissionResponse>> submit(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id,
            @RequestBody(required = false) HomeworkSubmissionRequest request
    ) {
        if (request == null) request = new HomeworkSubmissionRequest();
        HomeworkSubmissionResponse response =
                homeworkService.submit(principal.userId(), id, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(response, "Homework submitted"));
    }
}
