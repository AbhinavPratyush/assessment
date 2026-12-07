package com.assessment.platform.service;

import com.assessment.platform.config.AuthenticatedPrincipal;
import com.assessment.platform.domain.*;
import com.assessment.platform.report.ReportDispatchService;
import com.assessment.platform.repository.*;
import com.assessment.platform.service.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminDashboardAndExportTest {

    @Mock private TestAttemptRepository testAttemptRepository;
    @Mock private ResultRepository resultRepository;
    @Mock private ReportRepository reportRepository;
    @Mock private ReportDispatchService reportDispatchService;
    @Mock private AnswerRepository answerRepository;
    @Mock private QuestionFlagRepository questionFlagRepository;

    private AdminDashboardService dashboardService;
    private AdminExportService exportService;

    @BeforeEach
    void setUp() {
        dashboardService = new AdminDashboardService(testAttemptRepository, resultRepository, reportRepository, reportDispatchService);
        exportService = new AdminExportService(testAttemptRepository, resultRepository, reportRepository, answerRepository, questionFlagRepository);
    }

    @Test
    void counsellorBlockedFromCrossSchoolReportAndCohortQuery() {
        AuthenticatedPrincipal counsellor = new AuthenticatedPrincipal("ADMIN", 2L, "ROLE_SCHOOL_COUNSELLOR", 10L);

        assertThatThrownBy(() -> dashboardService.listCohortAttempts(counsellor, 20L, null, null, null))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("own school");

        School otherSchool = mock(School.class);
        when(otherSchool.getId()).thenReturn(20L);
        Student student = new Student();
        student.setSchool(otherSchool);
        Report report = new Report();
        report.setStudent(student);
        when(reportRepository.findById(5L)).thenReturn(Optional.of(report));

        assertThatThrownBy(() -> dashboardService.resendReportEmail(counsellor, 5L))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("another school");
    }

    @Test
    void minimalPiiAndPilotCsvExportsOmitEmailsAndIncludeFlags() {
        School school = mock(School.class);
        when(school.getId()).thenReturn(10L);
        when(school.getCode()).thenReturn("KV-01");

        ClassGroup cg = new ClassGroup();
        cg.setCode("STREAM_CHOICE");

        Student student = mock(Student.class);
        when(student.getId()).thenReturn(99L);
        when(student.getSchool()).thenReturn(school);
        when(student.getClassLevel()).thenReturn(9);
        when(student.getSection()).thenReturn("A");
        when(student.getClassGroup()).thenReturn(cg);
        when(student.getDeletedAt()).thenReturn(null);

        TestDefinition def = mock(TestDefinition.class);
        when(def.getCode()).thenReturn("PTI-DRAFT-2");

        TestAttempt attempt = mock(TestAttempt.class);
        when(attempt.getId()).thenReturn(500L);
        when(attempt.getStudent()).thenReturn(student);
        when(attempt.getTestDefinition()).thenReturn(def);
        when(attempt.getStatus()).thenReturn("SUBMITTED");
        when(attempt.getLanguageUsed()).thenReturn("HI");

        when(testAttemptRepository.findAll()).thenReturn(List.of(attempt));
        when(resultRepository.findAll()).thenReturn(List.of());
        when(reportRepository.findAll()).thenReturn(List.of());

        AuthenticatedPrincipal admin = new AuthenticatedPrincipal("ADMIN", 1L, "ROLE_ADMIN", null);
        String cohortCsv = exportService.exportMinimalPiiCohortCsv(admin, null);
        assertThat(cohortCsv).contains("student_id,school_code,class_level");
        assertThat(cohortCsv).doesNotContain("email", "phone", "dob");

        Question q = mock(Question.class);
        when(q.getId()).thenReturn(7L);
        when(q.getExternalItemId()).thenReturn(1);
        when(q.getDimension()).thenReturn("EI");

        Answer ans = new Answer();
        ans.setAttempt(attempt);
        ans.setQuestion(q);
        ans.setBlockNumber(1);
        ans.setShownOrder("BA");
        ans.setChosenPole("E");
        ans.setResponseTimeMs(1850L);

        QuestionFlag flag = new QuestionFlag();
        flag.setAttempt(attempt);
        flag.setQuestion(q);

        when(answerRepository.findAll()).thenReturn(List.of(ans));
        when(questionFlagRepository.findAll()).thenReturn(List.of(flag));

        String pilotCsv = exportService.exportPilotItemAnalysisCsv(admin, null);
        assertThat(pilotCsv).contains("99,9,500,1,EI,1,BA,E,1850,HI,true");
    }
}

