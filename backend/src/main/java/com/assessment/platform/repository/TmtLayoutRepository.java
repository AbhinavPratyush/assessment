package com.assessment.platform.repository;

import com.assessment.platform.domain.TmtLayout;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TmtLayoutRepository extends JpaRepository<TmtLayout, Long> {
    List<TmtLayout> findByActiveTrueOrderByIdAsc();
    Optional<TmtLayout> findTopByPartTypeAndActiveTrueOrderByIdDesc(String partType);
}

