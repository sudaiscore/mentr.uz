package uz.mentr.api.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CreateAdminTeacherRequest {

    @NotBlank(message = "fullName is required")
    @Size(max = 255)
    private String fullName;

    @Size(max = 255)
    private String brandName;

    @NotBlank(message = "phone is required")
    @Size(max = 20)
    @Pattern(regexp = "^[+0-9]{7,20}$", message = "phone format is invalid")
    private String phone;

    @NotBlank(message = "password is required")
    @Size(min = 6, max = 100, message = "password must be between 6 and 100 characters")
    private String password;
}
