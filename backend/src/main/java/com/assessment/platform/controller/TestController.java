package com.assessment.platform.controller;

import com.assessment.platform.config.AuthenticatedPrincipal;
import com.assessment.platform.dto.TestSummaryDto;
import com.assessment.platform.service.TestSelectionService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/tests")
public class TestController {

    private final TestSelectionService testSelectionService;

    public TestController(TestSelectionService testSelectionService) {
        this.testSelectionService = testSelectionService;
    }

    @GetMapping
    public List<TestSummaryDto> listAvailableTests(@AuthenticationPrincipal AuthenticatedPrincipal principal) {
        return testSelectionService.getAvailableTests(principal.id());
    }
}

