package uz.mentr.api.student.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

/** Compact student row for list responses. */
@Data
@Builder
public class StudentListItemResponse {
    private String id;
    private String firstName;
    private String lastName;
    private String fullName;
    private String phone;
    private String status;
    private Instant createdAt;
}
