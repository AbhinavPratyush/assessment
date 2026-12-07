package com.assessment.platform.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class AdminDtos {

    public record AdminLoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record AdminUserDto(
            Long id,
            String email,
            String fullName,
            String role,
            Long schoolId,
            String schoolName
    ) {}

    public record AdminLoginResponse(
            String accessToken,
            long expiresInSeconds,
            AdminUserDto user
    ) {}

    public record CohortAttemptRowDto(
            Long attemptId,
            Long studentId,
            String rollNo,
            String studentName,
            Long schoolId,
            String schoolName,
            int classLevel,
            String stream,
            String testCode,
            String status,
            String resultCode,
            Long reportId,
            String emailStatus,
            int retries,
            String startedAt,
            String submittedAt
    ) {}

    public record AdminQuestionDto(
            Long id,
            int externalItemId,
            String dimension,
            int blockNumber,
            boolean active,
            String poleA,
            String textEnA,
            String textHiA,
            String poleB,
            String textEnB,
            String textHiB
    ) {}

    public record AdminQuestionUpsertRequest(
            @Min(1) int externalItemId,
            @NotBlank @Pattern(regexp = "EI|SN|TF|JP") String dimension,
            @Min(1) @Max(4) int blockNumber,
            boolean active,
            @NotBlank String poleA,
            @NotBlank String textEnA,
            @NotBlank String textHiA,
            @NotBlank String poleB,
            @NotBlank String textEnB,
            @NotBlank String textHiB
    ) {}
}

