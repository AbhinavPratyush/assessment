package com.assessment.platform.service;

import com.assessment.platform.config.AuthenticatedPrincipal;
import com.assessment.platform.domain.Report;
import com.assessment.platform.domain.Result;
import com.assessment.platform.domain.Student;
import com.assessment.platform.domain.TestAttempt;
import com.assessment.platform.dto.AdminDtos.CohortAttemptRowDto;
import com.assessment.platform.report.ReportDispatchService;
import com.assessment.platform.repository.ReportRepository;
import com.assessment.platform.repository.ResultRepository;
import com.assessment.platform.repository.TestAttemptRepository;
import com.assessment.platform.service.exception.ApiException;
import com.assessment.platform.service.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminDashboardService {

    private final TestAttemptRepository testAttemptRepository;
    private final ResultRepository resultRepository;
    private final ReportRepository reportRepository;
    private final ReportDispatchService reportDispatchService;

    public AdminDashboardService(
            TestAttemptRepository testAttemptRepository,
            ResultRepository resultRepository,
            ReportRepository reportRepository,
            ReportDispatchService reportDispatchService
    ) {
        this.testAttemptRepository = testAttemptRepository;
        this.resultRepository = resultRepository;
        this.reportRepository = reportRepository;
        this.reportDispatchService = reportDispatchService;
    }

    @Transactional(readOnly = true)
    public List<CohortAttemptRowDto> listCohortAttempts(
            AuthenticatedPrincipal principal,
            Long schoolIdFilter,
            Integer classLevelFilter,
            String testCodeFilter,
            String statusFilter
    ) {
        Long effectiveSchoolId = resolveEffectiveSchoolId(principal, schoolIdFilter);

        Map<Long, Result> resultsByAttempt = resultRepository.findAll().stream()
                .collect(Collectors.toMap(r -> r.getAttempt().getId(), Function.identity(), (a, b) -> a));
        Map<Long, Report> reportsByAttempt = reportRepository.findAll().stream()
                .collect(Collectors.toMap(r -> r.getAttempt().getId(), Function.identity(), (a, b) -> a));

        return testAttemptRepository.findAll().stream()
                .filter(a -> a.getStudent().getDeletedAt() == null)
                .filter(a -> effectiveSchoolId == null || a.getStudent().getSchool().getId().equals(effectiveSchoolId))
                .filter(a -> classLevelFilter == null || a.getStudent().getClassLevel() == classLevelFilter)
                .filter(a -> testCodeFilter == null || testCodeFilter.isBlank() || a.getTestDefinition().getCode().equalsIgnoreCase(testCodeFilter))
                .filter(a -> statusFilter == null || statusFilter.isBlank() || a.getStatus().equalsIgnoreCase(statusFilter))
                .sorted((a, b) -> b.getStartedAt().compareTo(a.getStartedAt()))
                .map(a -> {
                    Student s = a.getStudent();
                    Result res = resultsByAttempt.get(a.getId());
                    Report rep = reportsByAttempt.get(a.getId());
                    return new CohortAttemptRowDto(
                            a.getId(),
                            s.getId(),
                            s.getRollNo(),
                            s.getFullName(),
                            s.getSchool().getId(),
                            s.getSchool().getName(),
                            s.getClassLevel(),
                            s.getStream(),
                            a.getTestDefinition().getCode(),
                            a.getStatus(),
                            res == null ? null : res.getResultCode(),
                            rep == null ? null : rep.getId(),
                            rep == null ? null : rep.getEmailStatus(),
                            rep == null ? 0 : rep.getRetries(),
                            a.getStartedAt().toString(),
                            a.getSubmittedAt() == null ? null : a.getSubmittedAt().toString()
                    );
                })
                .toList();
    }

    @Transactional(readOnly = true)
    public byte[] downloadReport(AuthenticatedPrincipal principal, Long reportId) {
        Report report = loadAuthorizedReport(principal, reportId);
        if (report.getPdfPath() == null) {
            throw new ResourceNotFoundException("PDF file is not generated yet.");
        }
        try {
            return Files.readAllBytes(Path.of(report.getPdfPath()));
        } catch (Exception e) {
            throw new ResourceNotFoundException("Report PDF file not found on storage.");
        }
    }

    @Transactional
    public void resendReportEmail(AuthenticatedPrincipal principal, Long reportId) {
        Report report = loadAuthorizedReport(principal, reportId);
        reportDispatchService.enqueueReportGeneration(report.getAttempt().getId());
    }

    public static Long resolveEffectiveSchoolId(AuthenticatedPrincipal principal, Long requestedSchoolId) {
        if ("ROLE_SCHOOL_COUNSELLOR".equals(principal.role())) {
            if (principal.schoolId() == null) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Missing School Scope", "COUNSELLOR_NO_SCHOOL",
                        "School counsellor account is not linked to any school.");
            }
            if (requestedSchoolId != null && !requestedSchoolId.equals(principal.schoolId())) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "CROSS_SCHOOL_ACCESS_DENIED",
                        "School counsellors can only access records for their own school.");
            }
            return principal.schoolId();
        }
        return requestedSchoolId;
    }

    private Report loadAuthorizedReport(AuthenticatedPrincipal principal, Long reportId) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Report not found: " + reportId));
        if ("ROLE_SCHOOL_COUNSELLOR".equals(principal.role())) {
            Long reportSchoolId = report.getStudent().getSchool().getId();
            if (principal.schoolId() == null || !principal.schoolId().equals(reportSchoolId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "CROSS_SCHOOL_ACCESS_DENIED",
                        "You do not have permission to access reports from another school.");
            }
        }
        return report;
    }
}

