package uz.mentr.api.upload;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.common.response.ApiResponse;
import uz.mentr.api.upload.dto.ConfirmUploadRequest;
import uz.mentr.api.upload.dto.CreateUploadUrlRequest;
import uz.mentr.api.upload.dto.UploadTargetResponse;
import uz.mentr.api.upload.dto.UploadedFileResponse;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/files")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('TEACHER','STUDENT')")
public class FilesController {

    private final FilesService filesService;

    @PostMapping("/upload-url")
    public ResponseEntity<ApiResponse<UploadTargetResponse>> createUploadUrl(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody CreateUploadUrlRequest request
    ) {
        UploadTargetResponse response = filesService.createUploadUrl(principal, request);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PostMapping("/confirm")
    public ResponseEntity<ApiResponse<UploadedFileResponse>> confirmUpload(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody ConfirmUploadRequest request
    ) {
        UploadedFileResponse response = filesService.confirmUpload(principal, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(response, "File metadata saved"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> delete(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable UUID id
    ) {
        filesService.delete(principal, id);
        return ResponseEntity.ok(ApiResponse.ok(null, "File deleted"));
    }
}
