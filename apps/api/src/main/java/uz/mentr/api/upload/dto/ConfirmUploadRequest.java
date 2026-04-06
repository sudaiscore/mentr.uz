package uz.mentr.api.upload.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Data;
import uz.mentr.api.upload.UploadedFileOwnerType;

@Data
public class ConfirmUploadRequest {

    @NotNull
    private UploadedFileOwnerType ownerType;

    @NotBlank
    private String bucketName;

    @NotBlank
    private String filePath;

    @NotBlank
    private String originalName;

    @NotBlank
    private String mimeType;

    @NotNull
    @Positive
    private Long fileSize;
}
