package com.assessment.platform.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record OtpRequestDto(
        @NotBlank(message = "Email is required")
        @Email(message = "Valid email is required")
        String email,
        String language
) {}

