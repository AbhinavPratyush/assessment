package com.assessment.platform.repository;

import com.assessment.platform.domain.EmailOtp;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface EmailOtpRepository extends JpaRepository<EmailOtp, Long> {
    Optional<EmailOtp> findTopByEmailIgnoreCaseAndConsumedAtIsNullOrderByCreatedAtDesc(String email);
}

