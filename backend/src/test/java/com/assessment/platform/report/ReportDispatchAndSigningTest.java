package com.assessment.platform.report;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.domain.*;
import com.assessment.platform.repository.ReportRepository;
import com.assessment.platform.repository.ResultRepository;
import com.assessment.platform.repository.TestAttemptRepository;
import com.assessment.platform.service.EmailService;
import com.assessment.platform.service.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReportDispatchAndSigningTest {

    @Mock private ReportRepository reportRepository;
    @Mock private TestAttemptRepository testAttemptRepository;
    @Mock private ResultRepository resultRepository;
    @Mock private BilingualReportHtmlBuilder htmlBuilder;
    @Mock private PdfReportRenderer pdfRenderer;
    @Mock private EmailService emailService;

    @TempDir Path tempDir;

    private AppProperties props;
    private ReportDispatchService service;

    @BeforeEach
    void setUp() {
        props = new AppProperties();
        props.getReport().setSigningSecret("test-report-signing-secret-123456");
        props.getReport().setStorageDir(tempDir.toString());
        service = new ReportDispatchService(
                reportRepository, testAttemptRepository, resultRepository,
                htmlBuilder, pdfRenderer, emailService, props, null
        );
    }

    @Test
    void verifiesSignedTokenAndBlocksCrossStudentAccess() throws Exception {
        Student owner = mock(Student.class);
        when(owner.getId()).thenReturn(1L);
        when(owner.getDeletedAt()).thenReturn(null);

        Path pdf = tempDir.resolve("sample.pdf");
        Files.writeString(pdf, "%PDF-1.4 test");

        Report report = mock(Report.class);
        when(report.getId()).thenReturn(42L);
        when(report.getStudent()).thenReturn(owner);
        when(report.getPdfPath()).thenReturn(pdf.toString());
        when(report.getTokenExpiresAt()).thenReturn(Instant.now().plus(2, ChronoUnit.HOURS));

        when(reportRepository.findById(42L)).thenReturn(Optional.of(report));

        String validToken = service.createSignedToken(42L, Instant.now().plus(1, ChronoUnit.HOURS).getEpochSecond());
        assertThat(service.loadPdfWithSignedToken(42L, validToken)).isNotEmpty();

        assertThatThrownBy(() -> service.loadPdfWithSignedToken(42L, validToken + "tamper"))
                .isInstanceOf(ApiException.class);

        assertThatThrownBy(() -> service.loadPdfForStudent(999L, 42L))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("another student");
    }

    @Test
    void retriesEmailDeliveryThreeTimesBeforeMarkingFailed() {
        Student student = new Student();
        student.setFullName("Aarav Kumar");
        student.setStudentEmail("aarav@example.com");
        student.setParentEmail("parent@example.com");
        TestAttempt attempt = mock(TestAttempt.class);
        when(attempt.getId()).thenReturn(10L);

        Report report = new Report();
        report.setStudent(student);
        report.setAttempt(attempt);
        report.setLanguage("EN");

        when(reportRepository.findById(7L)).thenReturn(Optional.of(report));
        when(reportRepository.save(any(Report.class))).thenAnswer(inv -> inv.getArgument(0));
        when(htmlBuilder.buildXhtml(any(), any(), any(), any())).thenReturn("<html/>");
        when(pdfRenderer.renderPdf(any())).thenReturn("%PDF-test".getBytes());
        doThrow(new RuntimeException("SMTP down")).when(emailService)
                .sendReportEmail(any(), any(), any(), any(), any(), any(), any());

        service.processReportDelivery(7L, 0L);

        verify(emailService, times(3)).sendReportEmail(any(), any(), any(), any(), any(), any(), any());
        assertThat(report.getRetries()).isEqualTo(3);
        assertThat(report.getEmailStatus()).isEqualTo("FAILED");
    }

    @Test
    void defersAsyncDispatchUntilAfterTransactionCommit() {
        Student student = new Student();
        student.setPreferredLanguage("BOTH");
        TestAttempt attempt = mock(TestAttempt.class);
        when(attempt.getStudent()).thenReturn(student);
        when(testAttemptRepository.findById(55L)).thenReturn(Optional.of(attempt));
        when(reportRepository.findByAttemptId(55L)).thenReturn(Optional.empty());
        when(reportRepository.save(any(Report.class))).thenAnswer(inv -> {
            Report r = inv.getArgument(0);
            try {
                var f = Report.class.getDeclaredField("id");
                f.setAccessible(true);
                f.set(r, 77L);
            } catch (Exception ignored) {}
            return r;
        });

        ReportDispatchService selfProxy = mock(ReportDispatchService.class);
        ReportDispatchService txService = new ReportDispatchService(
                reportRepository, testAttemptRepository, resultRepository,
                htmlBuilder, pdfRenderer, emailService, props, selfProxy
        );

        TransactionSynchronizationManager.initSynchronization();
        try {
            txService.enqueueReportGeneration(55L);
            verify(selfProxy, never()).dispatchAsync(any());

            for (TransactionSynchronization sync : TransactionSynchronizationManager.getSynchronizations()) {
                sync.afterCommit();
            }
            verify(selfProxy, times(1)).dispatchAsync(77L);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void recoversStuckPendingReportsViaScheduledSweep() {
        ReportDispatchService selfProxy = mock(ReportDispatchService.class);
        ReportDispatchService sweepService = new ReportDispatchService(
                reportRepository, testAttemptRepository, resultRepository,
                htmlBuilder, pdfRenderer, emailService, props, selfProxy
        );

        when(reportRepository.findStuckPendingReportIds(any(Instant.class))).thenReturn(List.of(1L, 2L));
        sweepService.recoverPendingReports();

        verify(selfProxy).dispatchAsync(1L);
        verify(selfProxy).dispatchAsync(2L);
    }
}

