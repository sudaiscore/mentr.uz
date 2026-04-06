package uz.mentr.api.parent;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.response.ApiResponse;
import uz.mentr.api.parent.dto.ParentChildResponse;
import uz.mentr.api.parent.dto.ParentMeResponse;

import java.util.List;

@RestController
@RequestMapping("/api/v1/parents")
@RequiredArgsConstructor
@PreAuthorize("hasRole('PARENT')")
public class ParentController {

    private final ParentService parentService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<ParentMeResponse>> me(
            @AuthenticationPrincipal AuthenticatedPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(parentService.getMyProfile(principal.userId())));
    }

    @GetMapping("/me/children")
    public ResponseEntity<ApiResponse<List<ParentChildResponse>>> children(
            @AuthenticationPrincipal AuthenticatedPrincipal principal
    ) {
        return ResponseEntity.ok(ApiResponse.ok(parentService.listMyChildren(principal.userId())));
    }
}
