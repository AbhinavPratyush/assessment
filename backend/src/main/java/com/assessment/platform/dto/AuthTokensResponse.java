package com.assessment.platform.dto;

public record AuthTokensResponse(
        String accessToken,
        String refreshToken,
        long expiresInSeconds,
        StudentProfileDto student
) {}

