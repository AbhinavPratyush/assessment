package com.assessment.platform.controller;

import com.assessment.platform.config.AuthenticatedPrincipal;
import com.assessment.platform.dto.AdminDtos.*;
import com.assessment.platform.dto.TmtDtos.TmtNormAgeCoverageDto;
import com.assessment.platform.dto.TmtDtos.TmtNormRowDto;
import com.assessment.platform.service.AdminAuthService;
import com.assessment.platform.service.AdminDashboardService;
import com.assessment.platform.service.AdminExportService;
import com.assessment.platform.service.AdminQuestionService;
import com.assessment.platform.tmt.TmtNormsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final AdminAuthService adminAuthService;
    private final AdminDashboardService dashboardService;
    private final AdminQuestionService questionService;
    private final AdminExportService exportService;
    private final TmtNormsService tmtNormsService;

    public AdminController(
            AdminAuthService adminAuthService,
            AdminDashboardService dashboardService,
            AdminQuestionService questionService,
            AdminExportService exportService,
            TmtNormsService tmtNormsService
    ) {
        this.adminAuthService = adminAuthService;
        this.dashboardService = dashboardService;
        this.questionService = questionService;
        this.exportService = exportService;
        this.tmtNormsService = tmtNormsService;
    }

    @PostMapping("/auth/login")
    public AdminLoginResponse login(@Valid @RequestBody AdminLoginRequest request, HttpServletRequest httpReq) {
        String forwarded = httpReq.getHeader("X-Forwarded-For");
        String ip = (forwarded != null && !forwarded.isBlank()) ? forwarded.split(",")[0].trim() : httpReq.getRemoteAddr();
        return adminAuthService.login(request, ip);
    }

    @GetMapping("/cohorts/attempts")
    @PreAuthorize("hasAnyRole('ADMIN', 'SCHOOL_COUNSELLOR')")
    public List<CohortAttemptRowDto> listCohortAttempts(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @RequestParam(required = false) Long schoolId,
            @RequestParam(required = false) Integer classLevel,
            @RequestParam(required = false) String testCode,
            @RequestParam(required = false) String status
    ) {
        return dashboardService.listCohortAttempts(principal, schoolId, classLevel, testCode, status);
    }

    @GetMapping("/reports/{reportId}/download")
    @PreAuthorize("hasAnyRole('ADMIN', 'SCHOOL_COUNSELLOR')")
    public ResponseEntity<byte[]> downloadReport(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long reportId
    ) {
        byte[] pdf = dashboardService.downloadReport(principal, reportId);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.attachment().filename("report-" + reportId + ".pdf").build());
        return ResponseEntity.ok().headers(headers).body(pdf);
    }

    @PostMapping("/reports/{reportId}/resend")
    @PreAuthorize("hasAnyRole('ADMIN', 'SCHOOL_COUNSELLOR')")
    public ResponseEntity<Map<String, Boolean>> resendReport(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long reportId
    ) {
        dashboardService.resendReportEmail(principal, reportId);
        return ResponseEntity.ok(Map.of("queued", true));
    }

    @GetMapping("/exports/cohorts.csv")
    @PreAuthorize("hasAnyRole('ADMIN', 'SCHOOL_COUNSELLOR')")
    public ResponseEntity<byte[]> exportCohortCsv(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @RequestParam(required = false) Long schoolId
    ) {
        String csv = exportService.exportMinimalPiiCohortCsv(principal, schoolId);
        return csvResponse("cohort-summary-minimal-pii.csv", csv);
    }

    @GetMapping("/exports/pilot-items.csv")
    @PreAuthorize("hasAnyRole('ADMIN', 'SCHOOL_COUNSELLOR')")
    public ResponseEntity<byte[]> exportPilotItemsCsv(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @RequestParam(required = false) Long schoolId
    ) {
        String csv = exportService.exportPilotItemAnalysisCsv(principal, schoolId);
        return csvResponse("pilot-item-analysis.csv", csv);
    }

    @GetMapping("/questions")
    @PreAuthorize("hasRole('ADMIN')")
    public List<AdminQuestionDto> listQuestions() {
        return questionService.listAll();
    }

    @PostMapping("/questions")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminQuestionDto createQuestion(@Valid @RequestBody AdminQuestionUpsertRequest request) {
        return questionService.create(request);
    }

    @PutMapping("/questions/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public AdminQuestionDto updateQuestion(@PathVariable Long id, @Valid @RequestBody AdminQuestionUpsertRequest request) {
        return questionService.update(id, request);
    }

    @PostMapping("/questions/reimport")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Integer> reimportQuestions() {
        return Map.of("importedCount", questionService.reimportSeed());
    }

    @GetMapping("/tmt/norms/coverage")
    @PreAuthorize("hasRole('ADMIN')")
    public List<TmtNormAgeCoverageDto> getNormsCoverage() {
        return tmtNormsService.getCoverageSummary();
    }

    @GetMapping("/tmt/norms")
    @PreAuthorize("hasRole('ADMIN')")
    public List<TmtNormRowDto> listNorms() {
        return tmtNormsService.listAll();
    }

    @PostMapping(value = "/tmt/norms/import", consumes = MediaType.TEXT_PLAIN_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Integer> importNormsCsv(@RequestBody String csvContent) {
        return Map.of("importedCount", tmtNormsService.importCsv(csvContent));
    }

    private ResponseEntity<byte[]> csvResponse(String filename, String csv) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.setContentDisposition(ContentDisposition.attachment().filename(filename).build());
        return ResponseEntity.ok().headers(headers).body(csv.getBytes(StandardCharsets.UTF_8));
    }
}

