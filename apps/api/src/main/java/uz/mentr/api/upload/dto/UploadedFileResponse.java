package uz.mentr.api.upload.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class UploadedFileResponse {
    private String id;
    private String ownerType;
    private String bucketName;
    private String filePath;
    private String originalName;
    private String mimeType;
    private long fileSize;
    private Instant createdAt;
}
