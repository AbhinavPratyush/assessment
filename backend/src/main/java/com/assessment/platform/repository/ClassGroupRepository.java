package com.assessment.platform.repository;

import com.assessment.platform.domain.ClassGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface ClassGroupRepository extends JpaRepository<ClassGroup, Long> {
    Optional<ClassGroup> findByCode(String code);
}

