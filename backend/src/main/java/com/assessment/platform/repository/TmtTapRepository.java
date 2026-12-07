package com.assessment.platform.repository;

import com.assessment.platform.domain.TmtTap;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TmtTapRepository extends JpaRepository<TmtTap, Long> {
    List<TmtTap> findByTrialIdOrderByTapIndexAsc(Long trialId);
}

