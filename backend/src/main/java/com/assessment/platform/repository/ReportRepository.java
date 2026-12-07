package com.assessment.platform.repository;

import com.assessment.platform.domain.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ReportRepository extends JpaRepository<Report, Long> {
    Optional<Report> findByAttemptId(Long attemptId);
    List<Report> findByStudentId(Long studentId);

    @Query("""
            select r from Report r
            join fetch r.attempt
            join fetch r.student s
            join fetch s.school
            join fetch s.classGroup
            where r.id = :id
            """)
    Optional<Report> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            select r.id from Report r
            where r.emailStatus = 'PENDING'
              and r.pdfPath is null
              and r.updatedAt < :cutoff
            order by r.id asc
            """)
    List<Long> findStuckPendingReportIds(@Param("cutoff") Instant cutoff);
}

