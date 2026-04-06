package uz.mentr.api.group;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.response.ApiResponse;
import uz.mentr.api.group.dto.*;

import java.util.UUID;

/**
 * Tenant-scoped group endpoints.
 * All endpoints are TEACHER-only. Tenant context resolved from JWT principal.
 */
@RestController
@RequestMapping("/api/v1/groups")
@RequiredArgsConstructor
@PreAuthorize("hasRole('TEACHER')")
public class GroupController {

    private final GroupService groupService;

    /** GET /api/v1/groups?search=&status=&page=&size= */
    @GetMapping
    public ResponseEntity<ApiResponse<GroupPageResponse>> list(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) GroupStatus status,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        GroupPageResponse response = groupService.list(principal.userId(), search, status, page, size);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    /** POST /api/v1/groups — create group + schedules atomically */
    @PostMapping
    public ResponseEntity<ApiResponse<GroupDetailResponse>> create(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody CreateGroupRequest request
    ) {
        GroupDetailResponse response = groupService.create(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response, "Group created"));
    }

    /** GET /api/v1/groups/{id} — full detail with schedules + active students */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<GroupDetailResponse>> get(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id
    ) {
        GroupDetailResponse response = groupService.get(principal.userId(), id);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    /**
     * PATCH /api/v1/groups/{id}
     * If request.schedules is provided, ALL existing schedules are replaced.
     */
    @PatchMapping("/{id}")
    public ResponseEntity<ApiResponse<GroupDetailResponse>> update(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody UpdateGroupRequest request
    ) {
        GroupDetailResponse response = groupService.update(principal.userId(), id, request);
        return ResponseEntity.ok(ApiResponse.ok(response, "Group updated"));
    }

    /** POST /api/v1/groups/{id}/students — add a student to this group */
    @PostMapping("/{id}/students")
    public ResponseEntity<ApiResponse<GroupStudentItemResponse>> addStudent(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody AddStudentToGroupRequest request
    ) {
        GroupStudentItemResponse response = groupService.addStudent(principal.userId(), id, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok(response, "Student added to group"));
    }

    /**
     * DELETE /api/v1/groups/{id}/students/{studentId}
     * Marks membership as LEFT — does not hard-delete.
     */
    @DeleteMapping("/{id}/students/{studentId}")
    public ResponseEntity<ApiResponse<Void>> removeStudent(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id,
            @PathVariable UUID studentId
    ) {
        groupService.removeStudent(principal.userId(), id, studentId);
        return ResponseEntity.ok(ApiResponse.ok(null, "Student removed from group"));
    }
}
