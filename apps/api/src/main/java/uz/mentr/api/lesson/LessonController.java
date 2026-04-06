package uz.mentr.api.lesson;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.response.ApiResponse;
import uz.mentr.api.lesson.dto.*;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Tenant-scoped lesson endpoints.
 * All endpoints are TEACHER-only.
 */
@RestController
@RequestMapping("/api/v1/lessons")
@RequiredArgsConstructor
@PreAuthorize("hasRole('TEACHER')")
public class LessonController {

    private final LessonService lessonService;

    /**
     * GET /api/v1/lessons
     * Params: from (yyyy-MM-dd), to, groupId, status, page, size.
     */
    @GetMapping
    public ResponseEntity<ApiResponse<LessonPageResponse>> list(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) UUID groupId,
            @RequestParam(required = false) LessonStatus status,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        LessonPageResponse response = lessonService.list(
                principal.userId(), from, to, groupId, status, page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    /**
     * GET /api/v1/lessons/calendar
     * Returns a flat list of lessons (max 92 days) for calendar rendering.
     */
    @GetMapping("/calendar")
    public ResponseEntity<ApiResponse<List<LessonCalendarItemResponse>>> calendar(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) UUID groupId
    ) {
        List<LessonCalendarItemResponse> response =
                lessonService.calendar(principal.userId(), from, to, groupId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    /** GET /api/v1/lessons/{id} — full detail, tenant-scoped. */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<LessonDetailResponse>> get(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id
    ) {
        LessonDetailResponse response = lessonService.get(principal.userId(), id);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    /**
     * POST /api/v1/lessons/generate
     * Generates lesson rows from active group schedules within a date range.
     * Idempotent: existing slots are skipped (returned as skippedCount).
     */
    @PostMapping("/generate")
    public ResponseEntity<ApiResponse<GenerateLessonsResponse>> generate(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody GenerateLessonsRequest request
    ) {
        GenerateLessonsResponse response = lessonService.generate(principal.userId(), request);
        return ResponseEntity.ok(ApiResponse.ok(response,
                response.getGeneratedCount() + " lessons generated"));
    }

    /**
     * POST /api/v1/lessons/{id}/reschedule
     * Updates start/end datetimes and sets status = RESCHEDULED.
     */
    @PostMapping("/{id}/reschedule")
    public ResponseEntity<ApiResponse<LessonDetailResponse>> reschedule(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody RescheduleLessonRequest request
    ) {
        LessonDetailResponse response = lessonService.reschedule(principal.userId(), id, request);
        return ResponseEntity.ok(ApiResponse.ok(response, "Lesson rescheduled"));
    }

    /**
     * POST /api/v1/lessons/{id}/cancel
     * Sets status = CANCELLED and stores cancellation metadata.
     */
    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<LessonDetailResponse>> cancel(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody CancelLessonRequest request
    ) {
        LessonDetailResponse response = lessonService.cancel(principal.userId(), id, request);
        return ResponseEntity.ok(ApiResponse.ok(response, "Lesson cancelled"));
    }
}
