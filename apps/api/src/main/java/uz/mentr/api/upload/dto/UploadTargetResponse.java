package uz.mentr.api.upload.dto;

import lombok.Builder;
import lombok.Data;

import java.util.Map;

@Data
@Builder
public class UploadTargetResponse {
    private String ownerType;
    private String bucketName;
    private String filePath;
    private String uploadUrl;
    private String method;
    private long expiresInSeconds;
    private Map<String, String> headers;
}
