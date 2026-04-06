package uz.mentr.api.teacher;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.response.ApiResponse;
import uz.mentr.api.teacher.dto.TeacherMeResponse;
import uz.mentr.api.teacher.dto.UpdateTeacherProfileRequest;

/**
 * Teacher self-profile endpoints.
 * Requires ROLE_TEACHER.
 */
@RestController
@RequestMapping("/api/v1/teachers")
@RequiredArgsConstructor
@PreAuthorize("hasRole('TEACHER')")
public class TeacherController {

    private final TeacherService teacherService;

    /** GET /api/v1/teachers/me — return the authenticated teacher's profile. */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<TeacherMeResponse>> getMyProfile(
            @AuthenticationPrincipal AuthenticatedPrincipal principal
    ) {
        TeacherMeResponse response = teacherService.getMyProfile(principal.userId());
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    /** PATCH /api/v1/teachers/me — update teacher's own profile. */
    @PatchMapping("/me")
    public ResponseEntity<ApiResponse<TeacherMeResponse>> updateMyProfile(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody UpdateTeacherProfileRequest request
    ) {
        TeacherMeResponse response = teacherService.updateMyProfile(principal.userId(), request);
        return ResponseEntity.ok(ApiResponse.ok(response, "Profile updated"));
    }
}
