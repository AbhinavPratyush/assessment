package com.assessment.platform.repository;

import com.assessment.platform.domain.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface QuestionRepository extends JpaRepository<Question, Long> {
    Optional<Question> findByTestDefinitionIdAndExternalItemId(Long testDefinitionId, int externalItemId);

    @Query("""
        SELECT DISTINCT q FROM Question q
        LEFT JOIN FETCH q.options
        WHERE q.testDefinition.id = :testDefId AND q.active = true
        ORDER BY q.blockNumber ASC, q.externalItemId ASC
    """)
    List<Question> findActiveWithOptionsByTestDefinitionId(@Param("testDefId") Long testDefId);

    List<Question> findByTestDefinitionIdOrderByExternalItemIdAsc(Long testDefinitionId);

    long countByTestDefinitionId(Long testDefinitionId);
}

