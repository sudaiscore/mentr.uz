package uz.mentr.api.admin.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class AdminAuditLogItemResponse {
    private String id;
    private String action;
    private String targetType;
    private String targetId;
    private String description;
    private String adminPhone;
    private Instant createdAt;
}
