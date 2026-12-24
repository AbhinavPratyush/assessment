package com.assessment.platform.controller;

import com.assessment.platform.config.JwtService;
import com.assessment.platform.repository.StudentRepository;
import com.assessment.platform.service.RegistrationService;
import com.assessment.platform.service.StudentDeletionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = StudentController.class,
        properties = {
                "spring.mvc.problemdetails.enabled=true",
                "spring.main.banner-mode=off"
        }
)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RegistrationService registrationService;

    @MockitoBean
    private StudentRepository studentRepository;

    @MockitoBean
    private StudentDeletionService studentDeletionService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void returnsFieldErrorsInsteadOfGenericInvalidRequestContentWhenProblemDetailsEnabled() throws Exception {
        String payload = """
                {
                  "fullName": "Homer",
                  "classLevel": 9,
                  "section": "A",
                  "otherSchoolName": "Sample School",
                  "rollNo": "12",
                  "dob": "2099-01-01",
                  "studentEmail": "homer@example.com",
                  "parentName": "Parent",
                  "parentPhone": "9876543210",
                  "parentEmail": "parent@example.com",
                  "board": "CBSE",
                  "preferredLanguage": "BOTH",
                  "consentAccepted": true,
                  "consentLanguage": "en"
                }
                """;

        mockMvc.perform(post("/api/v1/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.detail").value("One or more request fields failed validation."))
                .andExpect(jsonPath("$.errors.dob").value("Date of birth must be in the past"));
    }
}
