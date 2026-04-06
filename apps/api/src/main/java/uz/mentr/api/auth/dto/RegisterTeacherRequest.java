package uz.mentr.api.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Public registration request for a new teacher account.
 * The registered teacher is immediately logged in — response is
 * the same {@link LoginResponse} shape as a normal login.
 */
@Data
public class RegisterTeacherRequest {

    @NotBlank(message = "fullName is required")
    @Size(max = 255)
    private String fullName;

    /**
     * Phone number used as login identifier.
     * Must be unique. Stored as-is (no normalization in MVP).
     * Recommended format: +998XXXXXXXXX.
     */
    @NotBlank(message = "phone is required")
    @Size(min = 7, max = 20, message = "phone must be between 7 and 20 characters")
    private String phone;

    @NotBlank(message = "password is required")
    @Size(min = 8, message = "password must be at least 8 characters")
    private String password;
}
