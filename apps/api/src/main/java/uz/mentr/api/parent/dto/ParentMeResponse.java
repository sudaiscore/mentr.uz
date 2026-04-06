package uz.mentr.api.parent.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class ParentMeResponse {
    private String id;
    private String userId;
    private String fullName;
    private String phone;
    private Instant createdAt;
}
