package uz.mentr.api.student.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import uz.mentr.api.student.StudentStatus;

/**
 * Patch request for updating a student.
 * All fields are optional — only non-null fields are applied.
 */
@Data
public class UpdateStudentRequest {

    @Size(max = 120)
    private String firstName;

    @Size(max = 120)
    private String lastName;

    @Pattern(regexp = "^\\+?[0-9\\s\\-]{7,20}$", message = "Phone number format is invalid")
    private String phone;

    @Size(max = 2000)
    private String notes;

    /** Pass ACTIVE or INACTIVE to change enrollment status. */
    private StudentStatus status;
}
