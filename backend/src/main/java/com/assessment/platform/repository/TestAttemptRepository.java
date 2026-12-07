package com.assessment.platform.repository;

import com.assessment.platform.domain.TestAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;

public interface TestAttemptRepository extends JpaRepository<TestAttempt, Long> {
    List<TestAttempt> findByStudentIdOrderByStartedAtDesc(Long studentId);

    @Query("""
        SELECT COUNT(a) FROM TestAttempt a
        WHERE a.student.id = :studentId
          AND a.status = 'SUBMITTED'
          AND a.submittedAt >= :startOfDay
          AND a.submittedAt < :endOfDay
    """)
    long countSubmittedBetween(
            @Param("studentId") Long studentId,
            @Param("startOfDay") Instant startOfDay,
            @Param("endOfDay") Instant endOfDay
    );
}

