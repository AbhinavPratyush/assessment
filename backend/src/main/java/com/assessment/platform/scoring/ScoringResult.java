package com.assessment.platform.scoring;

import java.util.Map;

public record ScoringResult(
        String resultCode,
        Map<String, Object> scores
) {}

