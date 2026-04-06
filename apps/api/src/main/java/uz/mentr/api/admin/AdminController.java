package uz.mentr.api.admin;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import uz.mentr.api.admin.dto.AdminDashboardResponse;
import uz.mentr.api.admin.dto.AdminTeacherDetailResponse;
import uz.mentr.api.admin.dto.AdminTeacherPageResponse;
import uz.mentr.api.admin.dto.CreateAdminTeacherRequest;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.response.ApiResponse;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<AdminDashboardResponse>> dashboard() {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getDashboard()));
    }

    @GetMapping("/teachers")
    public ResponseEntity<ApiResponse<AdminTeacherPageResponse>> listTeachers(
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.listTeachers(search, page, size)));
    }

    @GetMapping("/teachers/{id}")
    public ResponseEntity<ApiResponse<AdminTeacherDetailResponse>> getTeacher(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(adminService.getTeacher(id)));
    }

    @PostMapping("/teachers")
    public ResponseEntity<ApiResponse<AdminTeacherDetailResponse>> createTeacher(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody CreateAdminTeacherRequest request
    ) {
        AdminTeacherDetailResponse response = adminService.createTeacher(principal.userId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(response, "Teacher created"));
    }

    @PostMapping("/teachers/{id}/activate")
    public ResponseEntity<ApiResponse<AdminTeacherDetailResponse>> activateTeacher(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                adminService.activateTeacher(principal.userId(), id),
                "Teacher activated"
        ));
    }

    @PostMapping("/teachers/{id}/suspend")
    public ResponseEntity<ApiResponse<AdminTeacherDetailResponse>> suspendTeacher(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                adminService.suspendTeacher(principal.userId(), id),
                "Teacher suspended"
        ));
    }
}
