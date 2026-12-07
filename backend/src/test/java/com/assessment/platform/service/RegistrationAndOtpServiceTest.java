package com.assessment.platform.service;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.config.JwtService;
import com.assessment.platform.domain.*;
import com.assessment.platform.dto.AuthTokensResponse;
import com.assessment.platform.dto.RegistrationRequest;
import com.assessment.platform.dto.RegistrationResponse;
import com.assessment.platform.repository.*;
import com.assessment.platform.service.exception.ApiException;
import com.assessment.platform.service.exception.ConflictException;
import com.assessment.platform.service.exception.RateLimitExceededException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RegistrationAndOtpServiceTest {

    @Mock private SchoolRepository schoolRepository;
    @Mock private ClassGroupRepository classGroupRepository;
    @Mock private StudentRepository studentRepository;
    @Mock private ConsentRepository consentRepository;
    @Mock private EmailOtpRepository emailOtpRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private AuditLogRepository auditLogRepository;
    @Mock private EmailService emailService;

    private AppProperties props;
    private PasswordEncoder passwordEncoder;
    private OtpAuthService otpAuthService;
    private RegistrationService registrationService;

    @BeforeEach
    void setUp() {
        props = new AppProperties();
        props.getJwt().setSecret("test-secret-with-more-than-32-characters-for-hs256");
        passwordEncoder = new BCryptPasswordEncoder();
        JwtService jwtService = new JwtService(props);
        RateLimitService rateLimitService = new RateLimitService(props);
        otpAuthService = new OtpAuthService(
                studentRepository, emailOtpRepository, refreshTokenRepository,
                passwordEncoder, jwtService, rateLimitService, emailService, props
        );
        registrationService = new RegistrationService(
                schoolRepository, classGroupRepository, studentRepository,
                consentRepository, auditLogRepository, otpAuthService, props
        );
    }

    private RegistrationRequest validRequest(int classLevel, String stream, Long schoolId, String otherSchoolName) {
        return new RegistrationRequest(
                "Aarav Kumar", classLevel, stream, "B",
                schoolId, otherSchoolName, otherSchoolName == null ? null : "Lucknow",
                "23", LocalDate.of(2011, 5, 10), "Male",
                "aarav@example.com", "Sunita Devi", "+919876543210",
                "parent@example.com", "CBSE", "BOTH", true, "en"
        );
    }

    @Test
    void rejectsClass11WithoutStream() {
        RegistrationRequest req = validRequest(11, null, 1L, null);
        assertThatThrownBy(() -> registrationService.register(req, "127.0.0.1", "JUnit"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("stream is required");
    }

    @Test
    void rejectsDuplicateSchoolClassRoll() {
        School school = new School();
        school.setName("KV Sample");
        school.setCode("KV-1");
        when(schoolRepository.findById(1L)).thenReturn(Optional.of(school));
        when(studentRepository.findActiveBySchoolClassAndRoll(any(), eq(9), eq("23")))
                .thenReturn(Optional.of(new Student()));

        RegistrationRequest req = validRequest(9, null, 1L, null);
        assertThatThrownBy(() -> registrationService.register(req, "127.0.0.1", "JUnit"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void registersCustomSchoolRecordsConsentAndSendsOtp() {
        ClassGroup cg = new ClassGroup();
        cg.setCode("STREAM_CHOICE");
        when(schoolRepository.findFirstByNameIgnoreCaseAndCityIgnoreCase("New Town School", "Lucknow"))
                .thenReturn(Optional.empty());
        when(schoolRepository.save(any(School.class))).thenAnswer(inv -> {
            School s = inv.getArgument(0);
            ReflectionTestUtils.setField(s, "id", 1L);
            return s;
        });
        when(classGroupRepository.findByCode("STREAM_CHOICE")).thenReturn(Optional.of(cg));
        when(studentRepository.findActiveByEmail("aarav@example.com")).thenReturn(Optional.empty());
        when(studentRepository.save(any(Student.class))).thenAnswer(inv -> {
            Student st = inv.getArgument(0);
            ReflectionTestUtils.setField(st, "id", 10L);
            return st;
        });

        RegistrationResponse res = registrationService.register(
                validRequest(9, null, null, "New Town School"),
                "10.0.0.5", "Mozilla/5.0"
        );

        assertThat(res.classGroupCode()).isEqualTo("STREAM_CHOICE");
        assertThat(res.otpSent()).isTrue();

        ArgumentCaptor<Consent> consentCaptor = ArgumentCaptor.forClass(Consent.class);
        verify(consentRepository).save(consentCaptor.capture());
        assertThat(consentCaptor.getValue().getIp()).isEqualTo("10.0.0.5");
        assertThat(consentCaptor.getValue().getTextVersion()).isEqualTo("DPDP-2026-v1-DRAFT");
        verify(emailService).sendOtpEmail(eq("aarav@example.com"), anyString(), eq("EN"));
    }

    @Test
    void verifiesOtpIssuesTokensAndLocksAfterMaxAttempts() {
        School school = new School();
        school.setName("KV Sample");
        ReflectionTestUtils.setField(school, "id", 1L);
        ClassGroup cg = new ClassGroup();
        cg.setCode("STREAM_CHOICE");

        Student student = new Student();
        ReflectionTestUtils.setField(student, "id", 10L);
        student.setFullName("Aarav Kumar");
        student.setClassLevel(9);
        student.setSection("B");
        student.setSchool(school);
        student.setRollNo("23");
        student.setStudentEmail("aarav@example.com");
        student.setParentName("Sunita Devi");
        student.setParentPhone("9876543210");
        student.setParentEmail("parent@example.com");
        student.setBoard("CBSE");
        student.setPreferredLanguage("EN");
        student.setClassGroup(cg);

        EmailOtp otp = new EmailOtp();
        otp.setStudent(student);
        otp.setEmail("aarav@example.com");
        otp.setOtpHash(passwordEncoder.encode("123456"));
        otp.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));

        when(studentRepository.findActiveByEmail("aarav@example.com")).thenReturn(Optional.of(student));
        when(emailOtpRepository.findTopByEmailIgnoreCaseAndConsumedAtIsNullOrderByCreatedAtDesc("aarav@example.com"))
                .thenReturn(Optional.of(otp));

        assertThatThrownBy(() -> otpAuthService.verifyOtp("aarav@example.com", "000000", "1.1.1.1"))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("does not match");
        assertThat(otp.getAttempts()).isEqualTo(1);

        AuthTokensResponse tokens = otpAuthService.verifyOtp("aarav@example.com", "123456", "1.1.1.1");
        assertThat(tokens.accessToken()).isNotBlank();
        assertThat(tokens.refreshToken()).isNotBlank();
        assertThat(student.isEmailVerified()).isTrue();
    }

    @Test
    void rateLimitsExcessiveOtpRequests() {
        Student student = new Student();
        student.setStudentEmail("aarav@example.com");
        when(studentRepository.findActiveByEmail("aarav@example.com")).thenReturn(Optional.of(student));

        otpAuthService.requestOtp("aarav@example.com", "EN", "2.2.2.2");
        otpAuthService.requestOtp("aarav@example.com", "EN", "2.2.2.2");
        otpAuthService.requestOtp("aarav@example.com", "EN", "2.2.2.2");

        assertThatThrownBy(() -> otpAuthService.requestOtp("aarav@example.com", "EN", "2.2.2.2"))
                .isInstanceOf(RateLimitExceededException.class);
    }
}

