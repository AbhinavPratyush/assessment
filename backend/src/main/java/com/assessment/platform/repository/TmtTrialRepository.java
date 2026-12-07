package com.assessment.platform.repository;

import com.assessment.platform.domain.TmtTrial;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TmtTrialRepository extends JpaRepository<TmtTrial, Long> {
    List<TmtTrial> findByAttemptIdOrderByIdAsc(Long attemptId);
    Optional<TmtTrial> findTopByAttemptIdAndPartTypeOrderByIdDesc(Long attemptId, String partType);
}

