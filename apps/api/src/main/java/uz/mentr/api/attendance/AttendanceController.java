package uz.mentr.api.attendance;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import uz.mentr.api.attendance.dto.*;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.response.ApiResponse;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @PostMapping("/lesson/{lessonId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<List<AttendanceItemResponse>>> bulkMark(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID lessonId,
            @Valid @RequestBody MarkAttendanceBulkRequest request
    ) {
        List<AttendanceItemResponse> response =
                attendanceService.bulkMark(principal.userId(), lessonId, request);
        return ResponseEntity.ok(ApiResponse.ok(response,
                response.size() + " attendance records saved"));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<AttendanceItemResponse>> updateSingle(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateAttendanceRequest request
    ) {
        AttendanceItemResponse response =
                attendanceService.updateSingle(principal.userId(), id, request);
        return ResponseEntity.ok(ApiResponse.ok(response, "Attendance updated"));
    }

    @GetMapping("/lesson/{lessonId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<LessonAttendanceResponse>> getLessonAttendance(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID lessonId
    ) {
        LessonAttendanceResponse response =
                attendanceService.getLessonAttendance(principal.userId(), lessonId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/student/{studentId}")
    @PreAuthorize("hasAnyRole('TEACHER','PARENT','STUDENT')")
    public ResponseEntity<ApiResponse<List<StudentAttendanceHistoryItem>>> getStudentHistory(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID studentId
    ) {
        List<StudentAttendanceHistoryItem> response =
                attendanceService.getStudentHistory(principal, studentId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @GetMapping("/group/{groupId}")
    @PreAuthorize("hasRole('TEACHER')")
    public ResponseEntity<ApiResponse<GroupAttendanceSummaryResponse>> getGroupSummary(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID groupId
    ) {
        GroupAttendanceSummaryResponse response =
                attendanceService.getGroupSummary(principal.userId(), groupId);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }
}
