package com.assessment.platform.service;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.domain.*;
import com.assessment.platform.dto.RegistrationRequest;
import com.assessment.platform.dto.RegistrationResponse;
import com.assessment.platform.repository.*;
import com.assessment.platform.service.exception.ApiException;
import com.assessment.platform.service.exception.ConflictException;
import com.assessment.platform.service.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class RegistrationService {

    private static final Logger log = LoggerFactory.getLogger(RegistrationService.class);

    private final SchoolRepository schoolRepository;
    private final ClassGroupRepository classGroupRepository;
    private final StudentRepository studentRepository;
    private final ConsentRepository consentRepository;
    private final AuditLogRepository auditLogRepository;
    private final OtpAuthService otpAuthService;
    private final AppProperties props;

    public RegistrationService(
            SchoolRepository schoolRepository,
            ClassGroupRepository classGroupRepository,
            StudentRepository studentRepository,
            ConsentRepository consentRepository,
            AuditLogRepository auditLogRepository,
            OtpAuthService otpAuthService,
            AppProperties props
    ) {
        this.schoolRepository = schoolRepository;
        this.classGroupRepository = classGroupRepository;
        this.studentRepository = studentRepository;
        this.consentRepository = consentRepository;
        this.auditLogRepository = auditLogRepository;
        this.otpAuthService = otpAuthService;
        this.props = props;
    }

    @Transactional
    public RegistrationResponse register(RegistrationRequest req, String clientIp, String userAgent) {
        if (req.classLevel() >= 11 && (req.stream() == null || req.stream().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Stream Required", "STREAM_REQUIRED",
                    "Academic stream is required for classes 11 and 12.");
        }

        School school = resolveSchool(req);
        String normalizedRoll = Student.normalizeRollNo(req.rollNo());
        String normalizedEmail = Student.normalizeEmail(req.studentEmail());

        if (studentRepository.findActiveBySchoolClassAndRoll(school.getId(), req.classLevel(), normalizedRoll).isPresent()) {
            throw new ConflictException("DUPLICATE_STUDENT_ROLL",
                    "A student with this school, class, and roll number is already registered.");
        }
        if (studentRepository.findActiveByEmail(normalizedEmail).isPresent()) {
            throw new ConflictException("DUPLICATE_STUDENT_EMAIL",
                    "An active registration already exists for this student email. Please sign in using OTP.");
        }

        String groupCode = req.classLevel() <= 10 ? "STREAM_CHOICE" : "STREAM_CHOSEN";
        ClassGroup classGroup = classGroupRepository.findByCode(groupCode)
                .orElseThrow(() -> new IllegalStateException("Missing class_group seed: " + groupCode));

        Student student = new Student();
        student.setFullName(req.fullName().trim());
        student.setClassLevel(req.classLevel());
        student.setStream(req.classLevel() >= 11 ? req.stream().trim() : null);
        student.setSection(req.section().trim().toUpperCase(Locale.ROOT));
        student.setSchool(school);
        student.setRollNo(normalizedRoll);
        student.setDob(req.dob());
        student.setGender(req.gender() == null || req.gender().isBlank() ? null : req.gender().trim());
        student.setStudentEmail(normalizedEmail);
        student.setParentName(req.parentName().trim());
        student.setParentPhone(req.parentPhone().trim());
        student.setParentEmail(req.parentEmail());
        student.setBoard(req.board());
        student.setPreferredLanguage(req.preferredLanguage());
        student.setClassGroup(classGroup);
        student.setEmailVerified(false);
        student = studentRepository.save(student);

        Consent consent = new Consent();
        consent.setStudent(student);
        consent.setParentName(req.parentName().trim());
        consent.setTextVersion(props.getConsentTextVersion());
        consent.setLanguage(req.consentLanguage() == null ? "en" : req.consentLanguage());
        consent.setAcceptedAt(Instant.now());
        consent.setIp(clientIp);
        consent.setUserAgent(userAgent != null && userAgent.length() > 500 ? userAgent.substring(0, 500) : userAgent);
        consentRepository.save(consent);

        AuditLog audit = new AuditLog();
        audit.setActorType("STUDENT");
        audit.setActorId(student.getId());
        audit.setAction("STUDENT_REGISTERED");
        audit.setTargetType("STUDENT");
        audit.setTargetId(student.getId());
        audit.setMetadata(Map.of(
                "schoolId", school.getId(),
                "classLevel", req.classLevel(),
                "classGroup", groupCode,
                "consentVersion", props.getConsentTextVersion()
        ));
        auditLogRepository.save(audit);

        String otpLang = "HI".equalsIgnoreCase(req.preferredLanguage()) || "hi".equalsIgnoreCase(req.consentLanguage())
                ? "HI" : "EN";
        otpAuthService.issueOtpForStudent(student, otpLang, clientIp);

        log.info("Registered studentId={} schoolId={} classGroup={}", student.getId(), school.getId(), groupCode);
        return new RegistrationResponse(
                student.getId(),
                groupCode,
                true,
                "Registration saved. Please enter the 6-digit verification code sent to your email."
        );
    }

    private School resolveSchool(RegistrationRequest req) {
        if (req.schoolId() != null) {
            return schoolRepository.findById(req.schoolId())
                    .filter(School::isActive)
                    .orElseThrow(() -> new ResourceNotFoundException("Selected school was not found."));
        }
        if (req.otherSchoolName() == null || req.otherSchoolName().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "School Required", "SCHOOL_REQUIRED",
                    "Please select a school or provide your school name.");
        }
        String name = req.otherSchoolName().trim();
        String city = req.otherSchoolCity() == null ? "" : req.otherSchoolCity().trim();
        return schoolRepository.findFirstByNameIgnoreCaseAndCityIgnoreCase(name, city)
                .orElseGet(() -> {
                    School custom = new School();
                    custom.setName(name);
                    custom.setCity(city);
                    custom.setBoard(req.board());
                    custom.setCustom(true);
                    custom.setCode("CUSTOM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
                    return schoolRepository.save(custom);
                });
    }
}

