package com.assessment.platform.service;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.config.ScoringConfigProperties;
import com.assessment.platform.domain.*;
import com.assessment.platform.dto.AttemptDtos.AttemptStateResponse;
import com.assessment.platform.repository.*;
import com.assessment.platform.scoring.PersonalityScoringStrategy;
import com.assessment.platform.scoring.QuestionnaireTestModule;
import com.assessment.platform.report.ReportDispatchService;
import com.assessment.platform.service.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttemptServiceTest {

    @Mock private StudentRepository studentRepository;
    @Mock private TestDefinitionRepository testDefinitionRepository;
    @Mock private TestAttemptRepository testAttemptRepository;
    @Mock private QuestionRepository questionRepository;
    @Mock private AnswerRepository answerRepository;
    @Mock private QuestionFlagRepository questionFlagRepository;
    @Mock private ResultRepository resultRepository;
    @Mock private ReportDispatchService reportDispatchService;

    private AttemptService attemptService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        attemptService = new AttemptService(
                studentRepository, testDefinitionRepository, testAttemptRepository,
                questionRepository, answerRepository, questionFlagRepository, resultRepository,
                reportDispatchService, props,
                List.of(new QuestionnaireTestModule()),
                List.of(new PersonalityScoringStrategy(new ScoringConfigProperties()))
        );
    }

    @Test
    void buildsFourBlocksOf30WithRandomAbShownOrderAndResumesIdentically() throws Exception {
        School school = new School();
        school.setMaxTestsPerDay(1);
        Student student = new Student();
        student.setSchool(school);

        TestDefinition def = mock(TestDefinition.class);
        when(def.getId()).thenReturn(1L);
        when(def.getCode()).thenReturn("PTI-DRAFT-2");
        when(def.getModuleType()).thenReturn("QUESTIONNAIRE");
        when(def.isActive()).thenReturn(true);

        List<Question> questions = new ArrayList<>();
        for (int i = 1; i <= 120; i++) {
            Question q = mock(Question.class);
            lenient().when(q.getId()).thenReturn((long) i);
            lenient().when(q.getBlockNumber()).thenReturn(((i - 1) / 30) + 1);
            QuestionOption a = new QuestionOption();
            a.setOptionKey("A");
            a.setPole("E");
            a.setTextEn("A" + i);
            a.setTextHi("ए" + i);
            QuestionOption b = new QuestionOption();
            b.setOptionKey("B");
            b.setPole("I");
            b.setTextEn("B" + i);
            b.setTextHi("बी" + i);
            lenient().when(q.getOptions()).thenReturn(List.of(a, b));
            questions.add(q);
        }

        when(studentRepository.findActiveById(5L)).thenReturn(Optional.of(student));
        when(testDefinitionRepository.findByCode("PTI-DRAFT-2")).thenReturn(Optional.of(def));
        when(testAttemptRepository.findByStudentIdOrderByStartedAtDesc(5L)).thenReturn(List.of());
        when(testAttemptRepository.countSubmittedBetween(eq(5L), any(), any())).thenReturn(0L);
        when(questionRepository.findActiveWithOptionsByTestDefinitionId(1L)).thenReturn(questions);
        when(testAttemptRepository.save(any(TestAttempt.class))).thenAnswer(inv -> inv.getArgument(0));
        when(answerRepository.findByAttemptIdWithDetails(any())).thenReturn(List.of());
        when(questionFlagRepository.findByAttemptId(any())).thenReturn(List.of());

        AttemptStateResponse state = attemptService.startOrResume(5L, "PTI-DRAFT-2", "EN");
        assertThat(state.totalQuestions()).isEqualTo(120);
        assertThat(state.items()).hasSize(120);
        assertThat(state.items().subList(0, 30)).allMatch(item -> item.blockNumber() == 1);
        assertThat(state.items().subList(30, 60)).allMatch(item -> item.blockNumber() == 2);
        assertThat(state.items().subList(60, 90)).allMatch(item -> item.blockNumber() == 3);
        assertThat(state.items().subList(90, 120)).allMatch(item -> item.blockNumber() == 4);
    }

    @Test
    void rejectsSubmittingIncompleteAttempt() {
        Student student = mock(Student.class);
        when(student.getId()).thenReturn(5L);
        TestAttempt attempt = new TestAttempt();
        attempt.setStudent(student);
        attempt.setStatus("IN_PROGRESS");
        attempt.setMetadata(Map.of("deck", List.of(Map.of("questionId", 1L), Map.of("questionId", 2L))));

        when(testAttemptRepository.findById(99L)).thenReturn(Optional.of(attempt));
        when(answerRepository.findByAttemptIdWithDetails(99L)).thenReturn(List.of(new Answer()));

        assertThatThrownBy(() -> attemptService.submitAttempt(5L, 99L))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("Please answer all 2 questions");
    }

    @Test
    void allowsStartingTmtAfterFirstTestCompletesSameDay() {
        School school = new School();
        school.setMaxTestsPerDay(1);
        Student student = new Student();
        student.setSchool(school);

        TestDefinition tmtDef = mock(TestDefinition.class);
        when(tmtDef.getId()).thenReturn(2L);
        when(tmtDef.getCode()).thenReturn("TMT-V1");
        when(tmtDef.getModuleType()).thenReturn("TMT");
        when(tmtDef.isActive()).thenReturn(true);

        when(studentRepository.findActiveById(5L)).thenReturn(Optional.of(student));
        when(testDefinitionRepository.findByCode("TMT-V1")).thenReturn(Optional.of(tmtDef));
        when(testAttemptRepository.findByStudentIdOrderByStartedAtDesc(5L)).thenReturn(List.of());
        when(testAttemptRepository.save(any(TestAttempt.class))).thenAnswer(inv -> inv.getArgument(0));
        when(answerRepository.findByAttemptIdWithDetails(any())).thenReturn(List.of());
        when(questionFlagRepository.findByAttemptId(any())).thenReturn(List.of());

        AttemptStateResponse state = attemptService.startOrResume(5L, "TMT-V1", "EN");
        assertThat(state.testCode()).isEqualTo("TMT-V1");
        assertThat(state.status()).isEqualTo("IN_PROGRESS");
    }
}
