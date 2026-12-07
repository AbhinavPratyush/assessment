package com.assessment.platform.repository;

import com.assessment.platform.domain.Answer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface AnswerRepository extends JpaRepository<Answer, Long> {
    Optional<Answer> findByAttemptIdAndQuestionId(Long attemptId, Long questionId);

    @Query("""
        SELECT a FROM Answer a
        JOIN FETCH a.question q
        JOIN FETCH a.chosenOption o
        WHERE a.attempt.id = :attemptId
        ORDER BY a.blockNumber ASC, a.displayIndex ASC
    """)
    List<Answer> findByAttemptIdWithDetails(@Param("attemptId") Long attemptId);

    long countByAttemptId(Long attemptId);
}

