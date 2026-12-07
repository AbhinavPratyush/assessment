package com.assessment.platform.config;

import com.assessment.platform.domain.AdminUser;
import com.assessment.platform.domain.School;
import com.assessment.platform.repository.AdminUserRepository;
import com.assessment.platform.repository.SchoolRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final AdminUserRepository adminUserRepository;
    private final SchoolRepository schoolRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${ADMIN_BOOTSTRAP_EMAIL:}")
    private String adminEmail;

    @Value("${ADMIN_BOOTSTRAP_PASSWORD:}")
    private String adminPassword;

    @Value("${COUNSELLOR_BOOTSTRAP_EMAIL:}")
    private String counsellorEmail;

    @Value("${COUNSELLOR_BOOTSTRAP_PASSWORD:}")
    private String counsellorPassword;

    public AdminBootstrapRunner(
            AdminUserRepository adminUserRepository,
            SchoolRepository schoolRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.adminUserRepository = adminUserRepository;
        this.schoolRepository = schoolRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminEmail != null && !adminEmail.isBlank() && adminPassword != null && !adminPassword.isBlank()) {
            if (adminUserRepository.findByEmailIgnoreCaseAndActiveTrue(adminEmail.trim()).isEmpty()) {
                AdminUser admin = new AdminUser();
                admin.setEmail(adminEmail.trim().toLowerCase());
                admin.setPasswordHash(passwordEncoder.encode(adminPassword));
                admin.setFullName("Platform Administrator");
                admin.setRole("ROLE_ADMIN");
                admin.setActive(true);
                adminUserRepository.save(admin);
                log.info("Bootstrapped ROLE_ADMIN user from environment configuration");
            }
        }

        if (counsellorEmail != null && !counsellorEmail.isBlank() && counsellorPassword != null && !counsellorPassword.isBlank()) {
            if (adminUserRepository.findByEmailIgnoreCaseAndActiveTrue(counsellorEmail.trim()).isEmpty()) {
                School defaultSchool = schoolRepository.findByActiveTrueOrderByNameAsc().stream().findFirst().orElse(null);
                if (defaultSchool != null) {
                    AdminUser counsellor = new AdminUser();
                    counsellor.setEmail(counsellorEmail.trim().toLowerCase());
                    counsellor.setPasswordHash(passwordEncoder.encode(counsellorPassword));
                    counsellor.setFullName("School Counsellor");
                    counsellor.setRole("ROLE_SCHOOL_COUNSELLOR");
                    counsellor.setSchool(defaultSchool);
                    counsellor.setActive(true);
                    adminUserRepository.save(counsellor);
                    log.info("Bootstrapped ROLE_SCHOOL_COUNSELLOR for schoolId={}", defaultSchool.getId());
                }
            }
        }
    }
}

