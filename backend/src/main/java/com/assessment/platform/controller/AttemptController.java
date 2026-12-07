package com.assessment.platform.controller;

import com.assessment.platform.config.AuthenticatedPrincipal;
import com.assessment.platform.dto.AttemptDtos.*;
import com.assessment.platform.service.AttemptService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/attempts")
public class AttemptController {

    private final AttemptService attemptService;

    public AttemptController(AttemptService attemptService) {
        this.attemptService = attemptService;
    }

    @PostMapping
    public AttemptStateResponse startOrResume(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @Valid @RequestBody StartAttemptRequest request
    ) {
        return attemptService.startOrResume(principal.id(), request.testCode(), request.languageUsed());
    }

    @GetMapping("/{id}")
    public AttemptStateResponse getState(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long id
    ) {
        return attemptService.getAttemptState(principal.id(), id);
    }

    @PutMapping("/{id}/answers")
    public SavedAnswerDto saveAnswer(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody SaveAnswerRequest request
    ) {
        return attemptService.saveAnswer(principal.id(), id, request);
    }

    @PostMapping("/{id}/flags")
    public ResponseEntity<Map<String, Boolean>> flagQuestion(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody FlagQuestionRequest request
    ) {
        attemptService.flagQuestion(principal.id(), id, request);
        return ResponseEntity.ok(Map.of("flagged", true));
    }

    @PostMapping("/{id}/submit")
    public SubmitAttemptResponse submit(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long id
    ) {
        return attemptService.submitAttempt(principal.id(), id);
    }
}

