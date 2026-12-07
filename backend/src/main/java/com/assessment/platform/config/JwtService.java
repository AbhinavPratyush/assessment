package com.assessment.platform.config;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Map;

@Service
public class JwtService {

    private final AppProperties props;
    private final SecretKey signingKey;

    public JwtService(AppProperties props) {
        this.props = props;
        this.signingKey = deriveKey(props.getJwt().getSecret());
    }

    private SecretKey deriveKey(String secret) {
        try {
            byte[] raw = (secret == null || secret.isBlank())
                    ? "fallback-dev-only-secret-key".getBytes(StandardCharsets.UTF_8)
                    : secret.getBytes(StandardCharsets.UTF_8);
            if (raw.length < 32) {
                raw = MessageDigest.getInstance("SHA-256").digest(raw);
            }
            return Keys.hmacShaKeyFor(raw);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public String issueStudentAccessToken(Long studentId, Long schoolId) {
        Instant now = Instant.now();
        Instant exp = now.plus(props.getJwt().getAccessTtlMinutes(), ChronoUnit.MINUTES);
        var builder = Jwts.builder()
                .subject("student:" + studentId)
                .claim("actorType", "STUDENT")
                .claim("uid", studentId)
                .claim("role", "ROLE_STUDENT");
        if (schoolId != null) {
            builder.claim("schoolId", schoolId);
        }
        return builder
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(signingKey)
                .compact();
    }

    public String issueAdminAccessToken(Long adminId, String role, Long schoolId) {
        Instant now = Instant.now();
        Instant exp = now.plus(props.getJwt().getAccessTtlMinutes(), ChronoUnit.MINUTES);
        var builder = Jwts.builder()
                .subject("admin:" + adminId)
                .claim("actorType", "ADMIN")
                .claim("uid", adminId)
                .claim("role", role);
        if (schoolId != null) {
            builder.claim("schoolId", schoolId);
        }
        return builder
                .issuedAt(Date.from(now))
                .expiration(Date.from(exp))
                .signWith(signingKey)
                .compact();
    }

    public AuthenticatedPrincipal parseAccessToken(String token) {
        Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        String actorType = claims.get("actorType", String.class);
        Long uid = claims.get("uid", Number.class).longValue();
        String role = claims.get("role", String.class);
        Number schoolNum = claims.get("schoolId", Number.class);
        Long schoolId = schoolNum == null ? null : schoolNum.longValue();
        return new AuthenticatedPrincipal(actorType, uid, role, schoolId);
    }

    public long getAccessTtlSeconds() {
        return props.getJwt().getAccessTtlMinutes() * 60L;
    }
}

