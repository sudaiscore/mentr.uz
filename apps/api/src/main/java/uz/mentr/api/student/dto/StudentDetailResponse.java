package uz.mentr.api.student.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

/** Full student detail for single-student GET. */
@Data
@Builder
public class StudentDetailResponse {
    private String id;
    private String firstName;
    private String lastName;
    private String fullName;
    private String phone;
    private String status;
    private String notes;
    private Instant createdAt;
    private Instant updatedAt;
    /** True if this student has a linked platform account. */
    private boolean hasUserAccount;
}
