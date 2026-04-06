package uz.mentr.api.parent.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class ParentChildResponse {
    private String id;
    private String firstName;
    private String lastName;
    private String fullName;
    private String phone;
    private String status;
    private Instant createdAt;
    private Instant updatedAt;
    private String notes;
    private boolean hasUserAccount;
}
