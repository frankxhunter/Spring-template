package com.xtemplatex.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ForgotPasswordRequest {
    @NotBlank(message = "The email is required")
    @Size(min = 8, max = 40, message = "Email must be between 8 and 40 characters")
    @Email
    private String email;
}
