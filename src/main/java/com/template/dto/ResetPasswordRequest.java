package com.template.dto;

import com.template.validators.annotations.SecurePassword;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ResetPasswordRequest {
    @NotBlank(message = "The token is required")
    private String token;

    @NotBlank(message = "The new password is required")
    @Size(min = 8, max = 20, message = "Password must be between 8 and 20 characters")
    @SecurePassword
    private String newPassword;
}
