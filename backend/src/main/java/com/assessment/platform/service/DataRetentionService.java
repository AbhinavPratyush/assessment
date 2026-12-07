package com.assessment.platform.service;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.domain.Student;
import com.assessment.platform.repository.StudentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class DataRetentionService {

    private static final Logger log = LoggerFactory.getLogger(DataRetentionService.class);

    private final StudentRepository studentRepository;
    private final StudentDeletionService studentDeletionService;
    private final AppProperties appProperties;

    public DataRetentionService(
            StudentRepository studentRepository,
            StudentDeletionService studentDeletionService,
            AppProperties appProperties
    ) {
        this.studentRepository = studentRepository;
        this.studentDeletionService = studentDeletionService;
        this.appProperties = appProperties;
    }

    @Scheduled(cron = "0 30 2 * * *")
    @Transactional
    public int purgeExpiredStudentPii() {
        int retentionDays = Math.max(30, appProperties.getDataRetentionDays());
        Instant cutoff = Instant.now().minus(retentionDays, ChronoUnit.DAYS);
        int count = 0;
        for (Student s : studentRepository.findAll()) {
            if (s.getDeletedAt() == null && s.getCreatedAt().isBefore(cutoff)) {
                studentDeletionService.deleteStudentData(s.getId());
                count++;
            }
        }
        if (count > 0) {
            log.info("DataRetentionService scrubbed {} expired student records", count);
        }
        return count;
    }
}

