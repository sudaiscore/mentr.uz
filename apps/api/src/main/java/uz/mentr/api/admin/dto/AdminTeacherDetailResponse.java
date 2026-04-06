package uz.mentr.api.admin.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
@Builder
public class AdminTeacherDetailResponse {
    private String id;
    private String userId;
    private String fullName;
    private String brandName;
    private String phone;
    private boolean active;
    private String status;
    private String accessSummary;
    private long studentsCount;
    private long groupsCount;
    private Instant createdAt;
    private Instant updatedAt;
    private List<AdminAuditLogItemResponse> recentAuditActions;
}
