package com.assessment.platform.scoring;

import com.assessment.platform.domain.Student;
import com.assessment.platform.domain.TestAttempt;
import com.assessment.platform.repository.TestAttemptRepository;
import com.assessment.platform.service.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Component
public class TmtTestModule implements TestModule {

    private final TestAttemptRepository testAttemptRepository;

    public TmtTestModule(TestAttemptRepository testAttemptRepository) {
        this.testAttemptRepository = testAttemptRepository;
    }

    @Override
    public String getTestCode() {
        return "TMT-V1";
    }

    @Override
    public String getModuleType() {
        return "TMT";
    }

    @Override
    public void validateCanStart(Student student) {
        int retakeDays = Math.max(1, student.getSchool().getTmtRetakeDays());
        Instant cutoff = Instant.now().minus(retakeDays, ChronoUnit.DAYS);
        Optional<TestAttempt> recentSubmitted = testAttemptRepository.findByStudentIdOrderByStartedAtDesc(student.getId())
                .stream()
                .filter(a -> "TMT-V1".equals(a.getTestDefinition().getCode()))
                .filter(a -> "SUBMITTED".equals(a.getStatus()))
                .filter(a -> a.getSubmittedAt() != null && a.getSubmittedAt().isAfter(cutoff))
                .findFirst();

        if (recentSubmitted.isPresent()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "Retake Cooldown", "TMT_RETAKE_COOLDOWN",
                    "Trail Making Activity can only be retaken after " + retakeDays + " days.");
        }
    }
}

