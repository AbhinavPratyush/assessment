package com.assessment.platform.service;

import com.assessment.platform.config.JwtService;
import com.assessment.platform.domain.AdminUser;
import com.assessment.platform.dto.AdminDtos.AdminLoginRequest;
import com.assessment.platform.dto.AdminDtos.AdminLoginResponse;
import com.assessment.platform.dto.AdminDtos.AdminUserDto;
import com.assessment.platform.repository.AdminUserRepository;
import com.assessment.platform.service.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminAuthService {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RateLimitService rateLimitService;

    public AdminAuthService(
            AdminUserRepository adminUserRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RateLimitService rateLimitService
    ) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.rateLimitService = rateLimitService;
    }

    @Transactional(readOnly = true)
    public AdminLoginResponse login(AdminLoginRequest req, String clientIp) {
        String normalizedEmail = req.email().trim().toLowerCase();
        rateLimitService.checkAdminLoginLimit(normalizedEmail + "|" + (clientIp == null ? "unknown" : clientIp));

        AdminUser user = adminUserRepository.findByEmailIgnoreCaseAndActiveTrue(normalizedEmail)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid Credentials", "INVALID_CREDENTIALS",
                        "Invalid email or password."));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid Credentials", "INVALID_CREDENTIALS",
                    "Invalid email or password.");
        }

        Long schoolId = user.getSchool() == null ? null : user.getSchool().getId();
        String schoolName = user.getSchool() == null ? null : user.getSchool().getName();
        String accessToken = jwtService.issueAdminAccessToken(user.getId(), user.getRole(), schoolId);

        return new AdminLoginResponse(
                accessToken,
                jwtService.getAccessTtlSeconds(),
                new AdminUserDto(user.getId(), user.getEmail(), user.getFullName(), user.getRole(), schoolId, schoolName)
        );
    }
}

