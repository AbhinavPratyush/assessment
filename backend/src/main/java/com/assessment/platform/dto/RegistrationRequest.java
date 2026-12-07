package com.assessment.platform.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record RegistrationRequest(
        @NotBlank(message = "Full name is required")
        @Size(max = 200)
        String fullName,

        @NotNull(message = "Class is required")
        @Min(8)
        @Max(12)
        Integer classLevel,

        @Size(max = 64)
        String stream,

        @NotBlank(message = "Section is required")
        @Size(max = 32)
        String section,

        Long schoolId,

        @Size(max = 255)
        String otherSchoolName,

        @Size(max = 120)
        String otherSchoolCity,

        @NotBlank(message = "Roll number is required")
        @Size(max = 64)
        String rollNo,

        @NotNull(message = "Date of birth is required")
        @Past(message = "Date of birth must be in the past")
        LocalDate dob,

        @Size(max = 32)
        String gender,

        @NotBlank(message = "Student email is required")
        @Email(message = "Valid student email is required")
        String studentEmail,

        @NotBlank(message = "Parent/guardian name is required")
        @Size(max = 200)
        String parentName,

        @NotBlank(message = "Parent phone is required")
        @Pattern(regexp = "^[0-9+\\-\\s]{8,20}$", message = "Valid parent phone number is required")
        String parentPhone,

        @NotBlank(message = "Parent email is required")
        @Email(message = "Valid parent email is required")
        String parentEmail,

        @NotBlank(message = "Board is required")
        @Pattern(regexp = "CBSE|BSEB|ICSE|OTHER", message = "Board must be CBSE, BSEB, ICSE, or OTHER")
        String board,

        @NotBlank(message = "Preferred report language is required")
        @Pattern(regexp = "EN|HI|BOTH", message = "Preferred language must be EN, HI, or BOTH")
        String preferredLanguage,

        @AssertTrue(message = "Verifiable parental/school consent is required")
        boolean consentAccepted,

        @Pattern(regexp = "en|hi", message = "Consent language must be en or hi")
        String consentLanguage
) {}

