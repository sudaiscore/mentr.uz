package uz.mentr.api.admin.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class AdminDashboardResponse {
    private long totalTeachers;
    private long totalStudents;
    private long totalParents;
    private long totalGroups;
    private long activeTeachers;
    private long suspendedTeachers;
    private List<AdminAuditLogItemResponse> recentActions;
}
