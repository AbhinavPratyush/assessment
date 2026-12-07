package com.assessment.platform.repository;

import com.assessment.platform.domain.Result;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ResultRepository extends JpaRepository<Result, Long> {
    Optional<Result> findByAttemptId(Long attemptId);
    Optional<Result> findTopByStudentIdAndTestDefinitionCodeOrderByComputedAtDesc(Long studentId, String testCode);
}

