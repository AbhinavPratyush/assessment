package com.assessment.platform.repository;

import com.assessment.platform.domain.AdminUser;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AdminUserRepository extends JpaRepository<AdminUser, Long> {
    Optional<AdminUser> findByEmailIgnoreCaseAndActiveTrue(String email);
}

