package com.assessment.platform.service;

import com.assessment.platform.domain.*;
import com.assessment.platform.dto.TestSummaryDto;
import com.assessment.platform.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TestSelectionAndDeletionServiceTest {

    @Mock private StudentRepository studentRepository;
    @Mock private TestDefinitionRepository testDefinitionRepository;
    @Mock private TestAttemptRepository testAttemptRepository;
    @Mock private ConsentRepository consentRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private ReportRepository reportRepository;

    private TestSelectionService testSelectionService;
    private StudentDeletionService studentDeletionService;

    @BeforeEach
    void setUp() {
        testSelectionService = new TestSelectionService(studentRepository, testDefinitionRepository, testAttemptRepository);
        studentDeletionService = new StudentDeletionService(studentRepository, consentRepository, refreshTokenRepository, auditLogRepository, reportRepository);
    }

    @Test
    void enforcesDailyTestLimitPerSchool() {
        School school = new School();
        school.setMaxTestsPerDay(1);

        Student student = new Student();
        student.setSchool(school);

        TestDefinition q = mock(TestDefinition.class);
        when(q.getId()).thenReturn(1L);
        when(q.getCode()).thenReturn("PTI-DRAFT-2");
        when(q.getModuleType()).thenReturn("QUESTIONNAIRE");
        when(q.getNameEn()).thenReturn("Personality");
        when(q.getNameHi()).thenReturn("व्यक्तित्व");
        when(q.getDescriptionEn()).thenReturn("Desc");
        when(q.getDescriptionHi()).thenReturn("विवरण");
        when(q.getEstimatedMinutes()).thenReturn(35);
        when(q.getQuestionCount()).thenReturn(120);

        TestDefinition tmt = mock(TestDefinition.class);
        when(tmt.getId()).thenReturn(2L);
        when(tmt.getCode()).thenReturn("TMT-V1");
        when(tmt.getModuleType()).thenReturn("TMT");
        when(tmt.getNameEn()).thenReturn("TMT");
        when(tmt.getNameHi()).thenReturn("टीएमटी");
        when(tmt.getDescriptionEn()).thenReturn("Desc");
        when(tmt.getDescriptionHi()).thenReturn("विवरण");
        when(tmt.getEstimatedMinutes()).thenReturn(10);
        when(tmt.getQuestionCount()).thenReturn(50);

        TestAttempt completedQ = new TestAttempt();
        completedQ.setTestDefinition(q);
        completedQ.setStatus("SUBMITTED");

        when(studentRepository.findActiveById(10L)).thenReturn(Optional.of(student));
        when(testAttemptRepository.countSubmittedBetween(eq(10L), any(Instant.class), any(Instant.class))).thenReturn(1L);
        when(testAttemptRepository.findByStudentIdOrderByStartedAtDesc(10L)).thenReturn(List.of(completedQ));
        when(testDefinitionRepository.findByActiveTrueOrderByIdAsc()).thenReturn(List.of(q, tmt));

        List<TestSummaryDto> tests = testSelectionService.getAvailableTests(10L);

        assertThat(tests).hasSize(2);
        assertThat(tests.get(0).status()).isEqualTo("COMPLETED");
        assertThat(tests.get(0).dailyLimitReached()).isFalse();
        assertThat(tests.get(1).status()).isEqualTo("NOT_STARTED");
        assertThat(tests.get(1).dailyLimitReached()).isTrue();
        assertThat(tests.get(1).lockReason()).isEqualTo("DAILY_LIMIT_REACHED");
    }

    @Test
    void deletesAndScrubsPiiUnderDpdp() {
        Student student = new Student();
        student.setFullName("Aarav Kumar");
        student.setRollNo("23");
        student.setDob(LocalDate.of(2011, 5, 10));
        student.setStudentEmail("aarav@example.com");
        student.setParentName("Sunita Devi");
        student.setParentPhone("9876543210");
        student.setParentEmail("parent@example.com");

        Consent consent = new Consent();
        consent.setParentName("Sunita Devi");
        consent.setIp("1.2.3.4");
        consent.setUserAgent("Mozilla");

        when(studentRepository.findActiveById(10L)).thenReturn(Optional.of(student));
        when(consentRepository.findByStudentId(10L)).thenReturn(List.of(consent));

        studentDeletionService.deleteStudentData(10L);

        assertThat(student.getFullName()).isEqualTo("REDACTED");
        assertThat(student.getDeletedAt()).isNotNull();
        assertThat(student.getDob()).isNull();
        assertThat(student.getStudentEmail()).contains("@redacted.local");
        assertThat(consent.getParentName()).isEqualTo("REDACTED");
        assertThat(consent.getIp()).isNull();
        verify(refreshTokenRepository).revokeAllForStudent(eq(10L), any(Instant.class));
        verify(auditLogRepository).save(any(AuditLog.class));
    }
}

