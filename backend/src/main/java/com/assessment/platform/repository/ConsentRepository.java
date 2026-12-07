package com.assessment.platform.repository;

import com.assessment.platform.domain.Consent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ConsentRepository extends JpaRepository<Consent, Long> {
    List<Consent> findByStudentId(Long studentId);
}

