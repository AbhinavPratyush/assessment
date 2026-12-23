package com.assessment.platform.report;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.domain.Report;
import com.assessment.platform.domain.Result;
import com.assessment.platform.domain.Student;
import com.assessment.platform.domain.TestAttempt;
import com.assessment.platform.repository.ReportRepository;
import com.assessment.platform.repository.ResultRepository;
import com.assessment.platform.repository.TestAttemptRepository;
import com.assessment.platform.service.EmailService;
import com.assessment.platform.service.OtpAuthService;
import com.assessment.platform.service.exception.ApiException;
import com.assessment.platform.service.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ReportDispatchService {

    private static final Logger log = LoggerFactory.getLogger(ReportDispatchService.class);
    private static final int MAX_EMAIL_RETRIES = 3;

    public record ReportStatusDto(
            Long reportId,
            Long attemptId,
            String language,
            String emailStatus,
            int retries,
            boolean pdfReady,
            String downloadUrl,
            String tokenExpiresAt,
            List<BilingualReportHtmlBuilder.LanguageSummaryDto> summarySections
    ) {}

    private final ReportRepository reportRepository;
    private final TestAttemptRepository testAttemptRepository;
    private final ResultRepository resultRepository;
    private final BilingualReportHtmlBuilder htmlBuilder;
    private final PdfReportRenderer pdfRenderer;
    private final EmailService emailService;
    private final AppProperties appProperties;
    private final ReportDispatchService self;
    private final Set<Long> inFlightReportIds = ConcurrentHashMap.newKeySet();

    public ReportDispatchService(
            ReportRepository reportRepository,
            TestAttemptRepository testAttemptRepository,
            ResultRepository resultRepository,
            BilingualReportHtmlBuilder htmlBuilder,
            PdfReportRenderer pdfRenderer,
            EmailService emailService,
            AppProperties appProperties,
            @Lazy ReportDispatchService self
    ) {
        this.reportRepository = reportRepository;
        this.testAttemptRepository = testAttemptRepository;
        this.resultRepository = resultRepository;
        this.htmlBuilder = htmlBuilder;
        this.pdfRenderer = pdfRenderer;
        this.emailService = emailService;
        this.appProperties = appProperties;
        this.self = self;
    }

    @Transactional
    public Report enqueueReportGeneration(Long attemptId) {
        TestAttempt attempt = testAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Attempt not found: " + attemptId));

        Student student = attempt.getStudent();
        Report report = reportRepository.findByAttemptId(attemptId).orElseGet(Report::new);
        report.setAttempt(attempt);
        report.setStudent(student);
        report.setLanguage(student.getPreferredLanguage());
        report.setEmailStatus("PENDING");
        report.setRetries(0);
        report.setLastError(null);
        report.setUpdatedAt(Instant.now());
        report = reportRepository.save(report);

        final Long savedReportId = report.getId();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    if (self != null) {
                        self.dispatchAsync(savedReportId);
                    }
                }
            });
        } else if (self != null) {
            self.dispatchAsync(savedReportId);
        }
        return report;
    }

    @Scheduled(fixedDelayString = "${app.report.pending-sweep-ms:15000}")
    public void recoverPendingReports() {
        List<Long> stuckIds = reportRepository.findStuckPendingReportIds(Instant.now().minusSeconds(15));
        for (Long reportId : stuckIds) {
            if (!inFlightReportIds.contains(reportId)) {
                log.info("Recovering pending report reportId={}", reportId);
                if (self != null) {
                    self.dispatchAsync(reportId);
                } else {
                    processReportDelivery(reportId, 2000L);
                }
            }
        }
    }

    @Async
    public void dispatchAsync(Long reportId) {
        processReportDelivery(reportId, 2000L);
    }

    public void processReportDelivery(Long reportId, long initialBackoffMs) {
        if (reportId == null || !inFlightReportIds.add(reportId)) {
            return;
        }
        try {
            Report report = reportRepository.findByIdWithDetails(reportId)
                    .or(() -> reportRepository.findById(reportId))
                    .orElse(null);
            if (report == null) {
                log.warn("Skipping report generation; reportId={} not found", reportId);
                return;
            }

            Student student = report.getStudent();
            if (student == null || student.getDeletedAt() != null) {
                return;
            }

            log.info("Generating bilingual PDF report reportId={} attemptId={}", reportId, report.getAttempt().getId());
            try {
                Result personalityResult = resultRepository
                        .findTopByStudentIdAndTestDefinitionCodeOrderByComputedAtDesc(student.getId(), "PTI-DRAFT-2")
                        .orElse(null);
                Result tmtResult = resultRepository
                        .findTopByStudentIdAndTestDefinitionCodeOrderByComputedAtDesc(student.getId(), "TMT-V1")
                        .orElse(null);

                String xhtml = htmlBuilder.buildXhtml(student, personalityResult, tmtResult, report.getLanguage());
                byte[] pdfBytes = pdfRenderer.renderPdf(xhtml);

                Path storageDir = Path.of(appProperties.getReport().getStorageDir());
                Files.createDirectories(storageDir);
                String filename = "report-student-" + student.getId() + "-attempt-" + report.getAttempt().getId() + ".pdf";
                Path pdfPath = storageDir.resolve(filename);
                Files.write(pdfPath, pdfBytes);
                log.info("Stored bilingual PDF reportId={} bytes={}", reportId, pdfBytes.length);

                Instant expiresAt = Instant.now().plus(appProperties.getReport().getDownloadTtlHours(), ChronoUnit.HOURS);
                String rawToken = createSignedToken(report.getId(), expiresAt.getEpochSecond());

                report.setPdfPath(pdfPath.toAbsolutePath().toString());
                report.setDownloadTokenHash(OtpAuthService.sha256(rawToken));
                report.setTokenExpiresAt(expiresAt);
                report.setUpdatedAt(Instant.now());
                reportRepository.save(report);

                String downloadUrl = appProperties.getApiBaseUrl() + "/api/v1/reports/" + report.getId() + "/download?token=" + rawToken;
                sendWithRetries(report, student, downloadUrl, pdfBytes, filename, initialBackoffMs);
            } catch (Exception e) {
                log.error("Report generation failed reportId={} error={}", reportId, e.getClass().getSimpleName(), e);
                report.setEmailStatus("FAILED");
                report.setLastError(e.getMessage());
                report.setUpdatedAt(Instant.now());
                reportRepository.save(report);
            }
        } finally {
            inFlightReportIds.remove(reportId);
        }
    }

    private void sendWithRetries(
            Report report,
            Student student,
            String downloadUrl,
            byte[] pdfBytes,
            String filename,
            long initialBackoffMs
    ) {
        String firstName = student.getFullName().split("\\s+")[0];
        for (int attempt = 1; attempt <= MAX_EMAIL_RETRIES; attempt++) {
            try {
                emailService.sendReportEmail(
                        student.getStudentEmail(),
                        student.getParentEmail(),
                        firstName,
                        report.getLanguage(),
                        downloadUrl,
                        pdfBytes,
                        filename
                );
                report.setEmailStatus("SENT");
                report.setSentAt(Instant.now());
                report.setLastError(null);
                report.setUpdatedAt(Instant.now());
                reportRepository.save(report);
                return;
            } catch (Exception ex) {
                report.setRetries(attempt);
                report.setLastError(ex.getClass().getSimpleName() + ": " + ex.getMessage());
                report.setUpdatedAt(Instant.now());
                reportRepository.save(report);
                log.warn("Email send attempt {} failed for reportId={}", attempt, report.getId());
                if (attempt < MAX_EMAIL_RETRIES && initialBackoffMs > 0) {
                    try {
                        Thread.sleep(initialBackoffMs * (1L << (attempt - 1)));
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }
        }
        report.setEmailStatus("FAILED");
        report.setUpdatedAt(Instant.now());
        reportRepository.save(report);
    }

    @Transactional(readOnly = true)
    public ReportStatusDto getStatusByAttempt(Long studentId, Long attemptId) {
        TestAttempt attempt = testAttemptRepository.findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException("Attempt not found."));
        if (!attempt.getStudent().getId().equals(studentId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "REPORT_ACCESS_DENIED",
                    "You do not have access to this report.");
        }

        Student student = attempt.getStudent();
        Result personalityResult = resultRepository
                .findTopByStudentIdAndTestDefinitionCodeOrderByComputedAtDesc(student.getId(), "PTI-DRAFT-2")
                .orElse(null);
        Result tmtResult = resultRepository
                .findTopByStudentIdAndTestDefinitionCodeOrderByComputedAtDesc(student.getId(), "TMT-V1")
                .orElse(null);

        Optional<Report> opt = reportRepository.findByAttemptId(attemptId);
        if (opt.isEmpty()) {
            String lang = student.getPreferredLanguage();
            return new ReportStatusDto(null, attemptId, lang,
                    "PENDING", 0, false, null, null,
                    htmlBuilder.buildOnScreenSummary(student, personalityResult, tmtResult, lang));
        }
        Report r = opt.get();
        boolean ready = r.getPdfPath() != null && Files.exists(Path.of(r.getPdfPath()));
        String url = null;
        if (ready && r.getTokenExpiresAt() != null && r.getTokenExpiresAt().isAfter(Instant.now())) {
            String token = createSignedToken(r.getId(), r.getTokenExpiresAt().getEpochSecond());
            url = "/api/v1/reports/" + r.getId() + "/download?token=" + token;
        }
        return new ReportStatusDto(
                r.getId(),
                attemptId,
                r.getLanguage(),
                r.getEmailStatus(),
                r.getRetries(),
                ready,
                url,
                r.getTokenExpiresAt() == null ? null : r.getTokenExpiresAt().toString(),
                htmlBuilder.buildOnScreenSummary(student, personalityResult, tmtResult, r.getLanguage())
        );
    }

    @Transactional(readOnly = true)
    public byte[] loadPdfForStudent(Long studentId, Long reportId) {
        Report r = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found."));
        if (!r.getStudent().getId().equals(studentId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "REPORT_ACCESS_DENIED",
                    "Students cannot access another student's report.");
        }
        return readPdfBytes(r);
    }

    @Transactional(readOnly = true)
    public byte[] loadPdfWithSignedToken(Long reportId, String token) {
        Report r = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found."));
        if (r.getStudent().getDeletedAt() != null) {
            throw new ApiException(HttpStatus.GONE, "Report Deleted", "REPORT_DELETED",
                    "This report is no longer available.");
        }
        verifySignedToken(r, token);
        return readPdfBytes(r);
    }

    public String createSignedToken(Long reportId, long expiresAtEpochSec) {
        String payload = reportId + "." + expiresAtEpochSec;
        String sig = hmacHex(payload);
        return payload + "." + sig;
    }

    private void verifySignedToken(Report r, String token) {
        if (token == null || token.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Missing Token", "MISSING_REPORT_TOKEN",
                    "A valid download token is required.");
        }
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Invalid Token", "INVALID_REPORT_TOKEN",
                    "Invalid report download token.");
        }
        long tokenReportId;
        long exp;
        try {
            tokenReportId = Long.parseLong(parts[0]);
            exp = Long.parseLong(parts[1]);
        } catch (NumberFormatException e) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Invalid Token", "INVALID_REPORT_TOKEN", "Malformed token.");
        }
        if (tokenReportId != r.getId()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Invalid Token", "INVALID_REPORT_TOKEN", "Token mismatch.");
        }
        String expectedSig = hmacHex(parts[0] + "." + parts[1]);
        if (!MessageDigest.isEqual(expectedSig.getBytes(StandardCharsets.UTF_8), parts[2].getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Invalid Signature", "INVALID_REPORT_SIGNATURE",
                    "Report download signature verification failed.");
        }
        if (Instant.now().getEpochSecond() > exp || (r.getTokenExpiresAt() != null && r.getTokenExpiresAt().isBefore(Instant.now()))) {
            throw new ApiException(HttpStatus.GONE, "Link Expired", "REPORT_LINK_EXPIRED",
                    "This download link has expired.");
        }
    }

    private byte[] readPdfBytes(Report r) {
        if (r.getPdfPath() == null) {
            throw new ResourceNotFoundException("Report PDF is still being generated.");
        }
        try {
            return Files.readAllBytes(Path.of(r.getPdfPath()));
        } catch (IOException e) {
            throw new ResourceNotFoundException("Report PDF file not found on storage.");
        }
    }

    private String hmacHex(String payload) {
        try {
            String secret = appProperties.getReport().getSigningSecret();
            if (secret == null || secret.isBlank()) {
                secret = "dev-fallback-report-signing-secret";
            }
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("HMAC calculation failed", e);
        }
    }
}

