package uz.mentr.api.teacher.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class TeacherMeResponse {
    private String id;           // teacher_profiles.id = tenant ID
    private String userId;
    private String fullName;
    private Instant createdAt;
}
