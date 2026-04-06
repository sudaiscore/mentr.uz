package uz.mentr.api.student.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateStudentRequest {

    @NotBlank(message = "First name is required")
    @Size(max = 120, message = "First name too long")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 120, message = "Last name too long")
    private String lastName;

    @Pattern(
        regexp = "^\\+?[0-9\\s\\-]{7,20}$",
        message = "Phone number format is invalid"
    )
    private String phone;       // optional

    @Size(max = 2000, message = "Notes too long")
    private String notes;        // optional
}
