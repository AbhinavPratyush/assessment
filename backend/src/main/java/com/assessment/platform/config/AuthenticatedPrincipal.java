package com.assessment.platform.config;

public record AuthenticatedPrincipal(
        String actorType,
        Long id,
        String role,
        Long schoolId
) {}

