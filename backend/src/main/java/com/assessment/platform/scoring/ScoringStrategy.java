package com.assessment.platform.scoring;

import com.assessment.platform.domain.Answer;
import com.assessment.platform.domain.TestAttempt;
import java.util.List;

public interface ScoringStrategy {
    String getTestCode();
    ScoringResult score(TestAttempt attempt, List<Answer> answers);
}

