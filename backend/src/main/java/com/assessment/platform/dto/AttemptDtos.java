package com.assessment.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;

public class AttemptDtos {

    public record StartAttemptRequest(
            @NotBlank String testCode,
            @Pattern(regexp = "EN|HI", message = "Language must be EN or HI") String languageUsed
    ) {}

    public record OptionDisplayDto(
            Long optionId,
            String textEn,
            String textHi
    ) {}

    public record AttemptQuestionDto(
            Long questionId,
            int blockNumber,
            int displayIndex,
            String shownOrder,
            List<OptionDisplayDto> options
    ) {}

    public record SavedAnswerDto(
            Long chosenOptionId,
            String shownOrder,
            Long responseTimeMs
    ) {}

    public record AttemptStateResponse(
            Long attemptId,
            String testCode,
            String status,
            String languageUsed,
            int totalQuestions,
            List<AttemptQuestionDto> items,
            Map<Long, SavedAnswerDto> savedAnswers,
            List<Long> flaggedQuestionIds
    ) {}

    public record SaveAnswerRequest(
            @NotNull Long questionId,
            @NotNull Long chosenOptionId,
            @NotBlank @Pattern(regexp = "AB|BA") String shownOrder,
            @NotNull Long responseTimeMs,
            @Pattern(regexp = "EN|HI") String languageUsed
    ) {}

    public record FlagQuestionRequest(
            @NotNull Long questionId,
            @Pattern(regexp = "EN|HI") String languageUsed,
            @Size(max = 500) String note
    ) {}

    public record SubmitAttemptResponse(
            Long attemptId,
            String status,
            int answeredCount,
            boolean reportQueued
    ) {}
}

