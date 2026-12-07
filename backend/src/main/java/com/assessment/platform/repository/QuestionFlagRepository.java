package com.assessment.platform.repository;

import com.assessment.platform.domain.QuestionFlag;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface QuestionFlagRepository extends JpaRepository<QuestionFlag, Long> {
    Optional<QuestionFlag> findByAttemptIdAndQuestionId(Long attemptId, Long questionId);
    List<QuestionFlag> findByAttemptId(Long attemptId);
}

