package com.assessment.platform.controller;

import com.assessment.platform.config.AuthenticatedPrincipal;
import com.assessment.platform.dto.RegistrationRequest;
import com.assessment.platform.dto.RegistrationResponse;
import com.assessment.platform.dto.StudentProfileDto;
import com.assessment.platform.repository.StudentRepository;
import com.assessment.platform.service.OtpAuthService;
import com.assessment.platform.service.RegistrationService;
import com.assessment.platform.service.StudentDeletionService;
import com.assessment.platform.service.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/students")
public class StudentController {

    private final RegistrationService registrationService;
    private final StudentRepository studentRepository;
    private final StudentDeletionService studentDeletionService;

    public StudentController(
            RegistrationService registrationService,
            StudentRepository studentRepository,
            StudentDeletionService studentDeletionService
    ) {
        this.registrationService = registrationService;
        this.studentRepository = studentRepository;
        this.studentDeletionService = studentDeletionService;
    }

    @PostMapping
    public ResponseEntity<RegistrationResponse> register(
            @Valid @RequestBody RegistrationRequest request,
            HttpServletRequest httpRequest
    ) {
        String ip = extractClientIp(httpRequest);
        String ua = httpRequest.getHeader("User-Agent");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(registrationService.register(request, ip, ua));
    }

    @GetMapping("/me")
    public StudentProfileDto me(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        return studentRepository.findActiveById(principal.id())
                .map(OtpAuthService::toProfileDto)
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
    }

    @DeleteMapping("/me")
    public ResponseEntity<Map<String, String>> deleteMe(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        studentDeletionService.deleteStudentData(principal.id());
        return ResponseEntity.ok(Map.of(
                "status", "DELETED",
                "message", "Your personal data has been removed in accordance with DPDP Act 2023."
        ));
    }

    private String extractClientIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }
}

