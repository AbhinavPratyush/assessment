package com.assessment.platform.repository;

import com.assessment.platform.domain.TmtNorm;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TmtNormRepository extends JpaRepository<TmtNorm, Long> {
    List<TmtNorm> findByAgeYearsOrderByImportedAtDesc(int ageYears);
    Optional<TmtNorm> findByAgeYearsAndMetricAndVersion(int ageYears, String metric, String version);
    List<TmtNorm> findAllByOrderByAgeYearsAscMetricAsc();
}

