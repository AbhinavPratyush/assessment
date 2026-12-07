package com.assessment.platform.controller;

import com.assessment.platform.dto.AuthTokensResponse;
import com.assessment.platform.dto.OtpRequestDto;
import com.assessment.platform.dto.OtpVerifyDto;
import com.assessment.platform.dto.RefreshTokenRequest;
import com.assessment.platform.service.OtpAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final OtpAuthService otpAuthService;

    public AuthController(OtpAuthService otpAuthService) {
        this.otpAuthService = otpAuthService;
    }

    @PostMapping("/otp/request")
    public ResponseEntity<Map<String, Object>> requestOtp(
            @Valid @RequestBody OtpRequestDto request,
            HttpServletRequest httpRequest
    ) {
        otpAuthService.requestOtp(request.email(), request.language(), extractClientIp(httpRequest));
        return ResponseEntity.ok(Map.of("otpSent", true));
    }

    @PostMapping("/otp/verify")
    public AuthTokensResponse verifyOtp(
            @Valid @RequestBody OtpVerifyDto request,
            HttpServletRequest httpRequest
    ) {
        return otpAuthService.verifyOtp(request.email(), request.otp(), extractClientIp(httpRequest));
    }

    @PostMapping("/refresh")
    public AuthTokensResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return otpAuthService.refresh(request.refreshToken());
    }

    private String extractClientIp(HttpServletRequest req) {
        String forwarded = req.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return req.getRemoteAddr();
    }
}

