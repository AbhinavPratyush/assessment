package com.assessment.platform.repository;

import com.assessment.platform.domain.School;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface SchoolRepository extends JpaRepository<School, Long> {
    List<School> findByActiveTrueOrderByNameAsc();
    Optional<School> findByCode(String code);
    Optional<School> findFirstByNameIgnoreCaseAndCityIgnoreCase(String name, String city);
}

