package com.assessment.platform.dto;

public record StudentProfileDto(
        Long id,
        String fullName,
        int classLevel,
        String stream,
        String section,
        String rollNo,
        String schoolName,
        String board,
        String preferredLanguage,
        String classGroupCode,
        boolean emailVerified
) {}

