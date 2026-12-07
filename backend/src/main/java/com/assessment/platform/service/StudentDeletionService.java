package com.assessment.platform.service;

import com.assessment.platform.domain.AuditLog;
import com.assessment.platform.domain.Consent;
import com.assessment.platform.domain.Report;
import com.assessment.platform.domain.Student;
import com.assessment.platform.repository.AuditLogRepository;
import com.assessment.platform.repository.ConsentRepository;
import com.assessment.platform.repository.RefreshTokenRepository;
import com.assessment.platform.repository.ReportRepository;
import com.assessment.platform.repository.StudentRepository;
import com.assessment.platform.service.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class StudentDeletionService {

    private static final Logger log = LoggerFactory.getLogger(StudentDeletionService.class);

    private final StudentRepository studentRepository;
    private final ConsentRepository consentRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final AuditLogRepository auditLogRepository;
    private final ReportRepository reportRepository;

    public StudentDeletionService(
            StudentRepository studentRepository,
            ConsentRepository consentRepository,
            RefreshTokenRepository refreshTokenRepository,
            AuditLogRepository auditLogRepository,
            ReportRepository reportRepository
    ) {
        this.studentRepository = studentRepository;
        this.consentRepository = consentRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.auditLogRepository = auditLogRepository;
        this.reportRepository = reportRepository;
    }

    @Transactional
    public void deleteStudentData(Long studentId) {
        Student student = studentRepository.findActiveById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Active student account not found."));

        Instant now = Instant.now();
        String redactedToken = UUID.randomUUID().toString().substring(0, 8);

        student.setFullName("REDACTED");
        student.setRollNo("REDACTED-" + studentId + "-" + redactedToken);
        student.setDob(null);
        student.setGender(null);
        student.setStudentEmail("deleted-" + studentId + "-" + redactedToken + "@redacted.local");
        student.setParentName("REDACTED");
        student.setParentPhone("0000000000");
        student.setParentEmail("deleted-parent-" + studentId + "@redacted.local");
        student.setEmailVerified(false);
        student.setDeletedAt(now);
        student.setUpdatedAt(now);
        studentRepository.save(student);

        List<Consent> consents = consentRepository.findByStudentId(studentId);
        for (Consent consent : consents) {
            consent.setParentName("REDACTED");
            consent.setIp(null);
            consent.setUserAgent(null);
        }
        consentRepository.saveAll(consents);

        refreshTokenRepository.revokeAllForStudent(studentId, now);

        for (Report report : reportRepository.findByStudentId(studentId)) {
            if (report.getPdfPath() != null) {
                try { Files.deleteIfExists(Path.of(report.getPdfPath())); } catch (Exception ignored) {}
                report.setPdfPath(null);
            }
            report.setDownloadTokenHash(null);
            reportRepository.save(report);
        }

        AuditLog audit = new AuditLog();
        audit.setActorType("STUDENT");
        audit.setActorId(studentId);
        audit.setAction("DPDP_DATA_DELETED");
        audit.setTargetType("STUDENT");
        audit.setTargetId(studentId);
        audit.setMetadata(Map.of("deletedAt", now.toString()));
        auditLogRepository.save(audit);

        log.info("Completed DPDP PII scrubbing for studentId={}", studentId);
    }
}

