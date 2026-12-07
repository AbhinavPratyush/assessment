package com.assessment.platform.repository;

import com.assessment.platform.domain.TestDefinition;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface TestDefinitionRepository extends JpaRepository<TestDefinition, Long> {
    List<TestDefinition> findByActiveTrueOrderByIdAsc();
    Optional<TestDefinition> findByCode(String code);
}

