package com.assessment.platform.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Map;

public class TmtDtos {

    public record TmtNodeDto(
            int seq,
            String labelEn,
            String labelHi,
            double x,
            double y
    ) {}

    public record TmtLayoutDto(
            String partType,
            String version,
            int canvasWidth,
            int canvasHeight,
            List<TmtNodeDto> nodes
    ) {}

    public record TmtTapInput(
            @NotBlank String target,
            @NotBlank String tapped,
            boolean correct,
            @PositiveOrZero double tMs,
            double x,
            double y
    ) {}

    public record SubmitTmtTrialRequest(
            @NotNull Long attemptId,
            @NotBlank @Pattern(regexp = "PRACTICE_A|TEST_A|PRACTICE_B|TEST_B") String partType,
            @Min(1) @Max(3) int trialNumber,
            boolean timedOut,
            String deviceType,
            String pointerType,
            Integer screenWidth,
            Integer screenHeight,
            String browser,
            @NotEmpty @Valid List<TmtTapInput> taps
    ) {}

    public record TmtTrialResponse(
            Long trialId,
            String partType,
            String status,
            long durationMs,
            int errorCount
    ) {}

    public record TmtNormEvaluation(
            boolean normsAvailable,
            Integer ageYears,
            Integer sampleSizeN,
            String band,
            Double zScoreA,
            Double zScoreB,
            String note
    ) {}

    public record TmtCompleteResponse(
            Long attemptId,
            String status,
            double timeASeconds,
            double timeBSeconds,
            int errorsA,
            int errorsB,
            double bMinusASeconds,
            double bOverARatio,
            boolean completedA,
            boolean completedB,
            TmtNormEvaluation normEvaluation
    ) {}

    public record TmtNormRowDto(
            Long id,
            int ageYears,
            String metric,
            double mean,
            double sd,
            int n,
            String scale,
            String source,
            String version
    ) {}

    public record TmtNormAgeCoverageDto(
            int ageYears,
            int minSampleN,
            boolean readyForUse,
            List<Map<String, Object>> metrics
    ) {}
}

