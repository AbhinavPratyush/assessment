package com.assessment.platform.service;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.config.JwtService;
import com.assessment.platform.domain.EmailOtp;
import com.assessment.platform.domain.RefreshToken;
import com.assessment.platform.domain.Student;
import com.assessment.platform.dto.AuthTokensResponse;
import com.assessment.platform.dto.StudentProfileDto;
import com.assessment.platform.repository.EmailOtpRepository;
import com.assessment.platform.repository.RefreshTokenRepository;
import com.assessment.platform.repository.StudentRepository;
import com.assessment.platform.service.exception.ApiException;
import com.assessment.platform.service.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class OtpAuthService {

    private static final Logger log = LoggerFactory.getLogger(OtpAuthService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final StudentRepository studentRepository;
    private final EmailOtpRepository emailOtpRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RateLimitService rateLimitService;
    private final EmailService emailService;
    private final AppProperties props;

    public OtpAuthService(
            StudentRepository studentRepository,
            EmailOtpRepository emailOtpRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RateLimitService rateLimitService,
            EmailService emailService,
            AppProperties props
    ) {
        this.studentRepository = studentRepository;
        this.emailOtpRepository = emailOtpRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.rateLimitService = rateLimitService;
        this.emailService = emailService;
        this.props = props;
    }

    @Transactional
    public void requestOtp(String email, String language, String clientIp) {
        String normalizedEmail = Student.normalizeEmail(email);
        rateLimitService.checkOtpRequestLimit(normalizedEmail + "|" + (clientIp == null ? "unknown" : clientIp));
        Student student = studentRepository.findActiveByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("No active registration found for this email."));
        issueOtpForStudent(student, language, clientIp);
    }

    @Transactional
    public void issueOtpForStudent(Student student, String language, String clientIp) {
        String code = String.format("%06d", RANDOM.nextInt(1_000_000));
        EmailOtp entity = new EmailOtp();
        entity.setStudent(student);
        entity.setEmail(student.getStudentEmail());
        entity.setOtpHash(passwordEncoder.encode(code));
        entity.setExpiresAt(Instant.now().plus(props.getOtp().getTtlMinutes(), ChronoUnit.MINUTES));
        entity.setRequestIp(clientIp);
        emailOtpRepository.save(entity);

        emailService.sendOtpEmail(student.getStudentEmail(), code, language);
        log.info("Issued OTP for studentId={}", student.getId());
    }

    @Transactional
    public AuthTokensResponse verifyOtp(String email, String otp, String clientIp) {
        String normalizedEmail = Student.normalizeEmail(email);
        rateLimitService.checkAuthVerifyLimit(normalizedEmail + "|" + (clientIp == null ? "unknown" : clientIp));

        Student student = studentRepository.findActiveByEmail(normalizedEmail)
                .orElseThrow(() -> new ResourceNotFoundException("No active registration found for this email."));

        EmailOtp latest = emailOtpRepository.findTopByEmailIgnoreCaseAndConsumedAtIsNullOrderByCreatedAtDesc(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "OTP Invalid", "OTP_NOT_FOUND",
                        "No active OTP found. Please request a new code."));

        Instant now = Instant.now();
        if (latest.getExpiresAt().isBefore(now)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "OTP Expired", "OTP_EXPIRED",
                    "This verification code has expired. Please request a new code.");
        }
        if (latest.getAttempts() >= props.getOtp().getMaxAttempts()) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "OTP Locked", "OTP_MAX_ATTEMPTS",
                    "Too many incorrect attempts. Please request a new code.");
        }

        if (!passwordEncoder.matches(otp, latest.getOtpHash())) {
            latest.setAttempts(latest.getAttempts() + 1);
            emailOtpRepository.save(latest);
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid OTP", "OTP_MISMATCH",
                    "The verification code does not match. Please try again.");
        }

        latest.setConsumedAt(now);
        emailOtpRepository.save(latest);

        if (!student.isEmailVerified()) {
            student.setEmailVerified(true);
            student.setUpdatedAt(now);
            studentRepository.save(student);
        }

        return issueTokensForStudent(student);
    }

    @Transactional
    public AuthTokensResponse refresh(String rawRefreshToken) {
        String hash = sha256(rawRefreshToken);
        RefreshToken existing = refreshTokenRepository.findByTokenHashAndRevokedAtIsNull(hash)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid Refresh Token", "INVALID_REFRESH_TOKEN",
                        "Session expired. Please sign in again."));

        if (existing.getExpiresAt().isBefore(Instant.now()) || existing.getStudent() == null) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Expired Refresh Token", "EXPIRED_REFRESH_TOKEN",
                    "Session expired. Please sign in again.");
        }

        Student student = studentRepository.findActiveById(existing.getStudent().getId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Account Unavailable", "ACCOUNT_DELETED",
                        "This account is no longer active."));

        existing.setRevokedAt(Instant.now());
        refreshTokenRepository.save(existing);

        return issueTokensForStudent(student);
    }

    private AuthTokensResponse issueTokensForStudent(Student student) {
        String accessToken = jwtService.issueStudentAccessToken(student.getId(), student.getSchool().getId());
        String rawRefresh = UUID.randomUUID() + "." + UUID.randomUUID();
        RefreshToken refresh = new RefreshToken();
        refresh.setStudent(student);
        refresh.setTokenHash(sha256(rawRefresh));
        refresh.setExpiresAt(Instant.now().plus(props.getJwt().getRefreshTtlDays(), ChronoUnit.DAYS));
        refreshTokenRepository.save(refresh);

        return new AuthTokensResponse(
                accessToken,
                rawRefresh,
                jwtService.getAccessTtlSeconds(),
                toProfileDto(student)
        );
    }

    public static StudentProfileDto toProfileDto(Student s) {
        return new StudentProfileDto(
                s.getId(),
                s.getFullName(),
                s.getClassLevel(),
                s.getStream(),
                s.getSection(),
                s.getRollNo(),
                s.getSchool().getName(),
                s.getBoard(),
                s.getPreferredLanguage(),
                s.getClassGroup().getCode(),
                s.isEmailVerified()
        );
    }

    public static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}

