package com.assessment.platform.repository;

import com.assessment.platform.domain.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ReportRepository extends JpaRepository<Report, Long> {
    Optional<Report> findByAttemptId(Long attemptId);
    List<Report> findByStudentId(Long studentId);
}

