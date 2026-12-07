package com.assessment.platform.repository;

import com.assessment.platform.domain.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    @Query("""
        SELECT s FROM Student s
        WHERE s.school.id = :schoolId
          AND s.classLevel = :classLevel
          AND UPPER(TRIM(s.rollNo)) = UPPER(TRIM(:rollNo))
          AND s.deletedAt IS NULL
    """)
    Optional<Student> findActiveBySchoolClassAndRoll(
            @Param("schoolId") Long schoolId,
            @Param("classLevel") int classLevel,
            @Param("rollNo") String rollNo
    );

    @Query("""
        SELECT s FROM Student s
        JOIN FETCH s.school
        JOIN FETCH s.classGroup
        WHERE LOWER(TRIM(s.studentEmail)) = LOWER(TRIM(:email))
          AND s.deletedAt IS NULL
    """)
    Optional<Student> findActiveByEmail(@Param("email") String email);

    @Query("""
        SELECT s FROM Student s
        JOIN FETCH s.school
        JOIN FETCH s.classGroup
        WHERE s.id = :id AND s.deletedAt IS NULL
    """)
    Optional<Student> findActiveById(@Param("id") Long id);
}

