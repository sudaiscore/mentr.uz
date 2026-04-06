package uz.mentr.api.upload;

import uz.mentr.api.auth.AuthenticatedPrincipal;
import uz.mentr.api.upload.dto.ConfirmUploadRequest;
import uz.mentr.api.upload.dto.CreateUploadUrlRequest;
import uz.mentr.api.upload.dto.UploadTargetResponse;
import uz.mentr.api.upload.dto.UploadedFileResponse;

import java.util.UUID;

public interface FilesService {
    UploadTargetResponse createUploadUrl(AuthenticatedPrincipal principal, CreateUploadUrlRequest request);
    UploadedFileResponse confirmUpload(AuthenticatedPrincipal principal, ConfirmUploadRequest request);
    void delete(AuthenticatedPrincipal principal, UUID fileId);
}
