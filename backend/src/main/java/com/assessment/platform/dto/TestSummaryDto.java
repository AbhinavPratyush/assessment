package com.assessment.platform.dto;

public record TestSummaryDto(
        String code,
        String moduleType,
        String nameEn,
        String nameHi,
        String descriptionEn,
        String descriptionHi,
        int estimatedMinutes,
        int questionCount,
        String status,
        Long activeAttemptId,
        Long latestCompletedAttemptId,
        boolean dailyLimitReached,
        String lockReason
) {}

