package uz.mentr.api.admin.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class AdminTeacherListItemResponse {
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
}
