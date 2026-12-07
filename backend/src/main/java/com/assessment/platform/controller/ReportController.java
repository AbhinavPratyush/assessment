package com.assessment.platform.controller;

import com.assessment.platform.config.AuthenticatedPrincipal;
import com.assessment.platform.report.ReportDispatchService;
import com.assessment.platform.report.ReportDispatchService.ReportStatusDto;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {

    private final ReportDispatchService reportDispatchService;

    public ReportController(ReportDispatchService reportDispatchService) {
        this.reportDispatchService = reportDispatchService;
    }

    @GetMapping("/by-attempt/{attemptId}")
    public ReportStatusDto getStatusByAttempt(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long attemptId
    ) {
        return reportDispatchService.getStatusByAttempt(principal.id(), attemptId);
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> downloadAuthenticated(
            @AuthenticationPrincipal AuthenticatedPrincipal principal,
            @PathVariable Long id
    ) {
        byte[] pdf = reportDispatchService.loadPdfForStudent(principal.id(), id);
        return pdfResponse(id, pdf);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadWithSignedToken(
            @PathVariable Long id,
            @RequestParam("token") String token
    ) {
        byte[] pdf = reportDispatchService.loadPdfWithSignedToken(id, token);
        return pdfResponse(id, pdf);
    }

    private ResponseEntity<byte[]> pdfResponse(Long id, byte[] pdf) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.inline().filename("assessment-report-" + id + ".pdf").build());
        return ResponseEntity.ok().headers(headers).body(pdf);
    }
}

