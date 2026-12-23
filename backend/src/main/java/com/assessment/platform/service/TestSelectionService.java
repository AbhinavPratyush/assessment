package com.assessment.platform.service;

import com.assessment.platform.domain.Student;
import com.assessment.platform.domain.TestAttempt;
import com.assessment.platform.domain.TestDefinition;
import com.assessment.platform.dto.TestSummaryDto;
import com.assessment.platform.repository.StudentRepository;
import com.assessment.platform.repository.TestAttemptRepository;
import com.assessment.platform.repository.TestDefinitionRepository;
import com.assessment.platform.service.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class TestSelectionService {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final StudentRepository studentRepository;
    private final TestDefinitionRepository testDefinitionRepository;
    private final TestAttemptRepository testAttemptRepository;

    public TestSelectionService(
            StudentRepository studentRepository,
            TestDefinitionRepository testDefinitionRepository,
            TestAttemptRepository testAttemptRepository
    ) {
        this.studentRepository = studentRepository;
        this.testDefinitionRepository = testDefinitionRepository;
        this.testAttemptRepository = testAttemptRepository;
    }

    @Transactional(readOnly = true)
    public List<TestSummaryDto> getAvailableTests(Long studentId) {
        Student student = studentRepository.findActiveById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student account not found."));

        LocalDate todayIst = LocalDate.now(IST);
        Instant startOfDay = todayIst.atStartOfDay(IST).toInstant();
        Instant endOfDay = todayIst.plusDays(1).atStartOfDay(IST).toInstant();

        long submittedToday = testAttemptRepository.countSubmittedBetween(studentId, startOfDay, endOfDay);
        boolean dailyLimitReached = submittedToday >= student.getSchool().getMaxTestsPerDay();

        List<TestAttempt> attempts = testAttemptRepository.findByStudentIdOrderByStartedAtDesc(studentId);
        Map<Long, List<TestAttempt>> byTestId = attempts.stream()
                .collect(Collectors.groupingBy(a -> a.getTestDefinition().getId()));

        List<TestDefinition> definitions = testDefinitionRepository.findByActiveTrueOrderByIdAsc();
        return definitions.stream().map(def -> {
            List<TestAttempt> testAttempts = byTestId.getOrDefault(def.getId(), List.of());
            TestAttempt inProgress = testAttempts.stream()
                    .filter(a -> "IN_PROGRESS".equals(a.getStatus()))
                    .findFirst()
                    .orElse(null);
            boolean completed = testAttempts.stream().anyMatch(a -> "SUBMITTED".equals(a.getStatus()));
            boolean inRetakeCooldown = false;
            if ("TMT".equals(def.getModuleType()) && completed) {
                Instant cutoff = Instant.now().minus(Math.max(1, student.getSchool().getTmtRetakeDays()), java.time.temporal.ChronoUnit.DAYS);
                inRetakeCooldown = testAttempts.stream()
                        .anyMatch(a -> "SUBMITTED".equals(a.getStatus()) && a.getSubmittedAt() != null && a.getSubmittedAt().isAfter(cutoff));
                if (!inRetakeCooldown) {
                    completed = false;
                }
            }

            String status = completed ? "COMPLETED" : (inProgress != null ? "IN_PROGRESS" : "NOT_STARTED");
            String lockReason = null;
            boolean blockedByDailyLimit = false;
            if (!"TMT".equals(def.getModuleType()) && !completed && inProgress == null && dailyLimitReached) {
                blockedByDailyLimit = true;
                lockReason = "DAILY_LIMIT_REACHED";
            } else if (inRetakeCooldown) {
                lockReason = "RETAKE_COOLDOWN";
            }
            TestAttempt latestSubmitted = testAttempts.stream()
                    .filter(a -> "SUBMITTED".equals(a.getStatus()))
                    .findFirst()
                    .orElse(null);

            return new TestSummaryDto(
                    def.getCode(),
                    def.getModuleType(),
                    def.getNameEn(),
                    def.getNameHi(),
                    def.getDescriptionEn(),
                    def.getDescriptionHi(),
                    def.getEstimatedMinutes(),
                    def.getQuestionCount(),
                    status,
                    inProgress == null ? null : inProgress.getId(),
                    latestSubmitted == null ? null : latestSubmitted.getId(),
                    blockedByDailyLimit,
                    lockReason
            );
        }).toList();
    }
}

