package com.assessment.platform.dto;

public record RegistrationResponse(
        Long studentId,
        String classGroupCode,
        boolean otpSent,
        String message
) {}

