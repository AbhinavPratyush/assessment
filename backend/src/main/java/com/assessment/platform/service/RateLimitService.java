package com.assessment.platform.service;

import com.assessment.platform.config.AppProperties;
import com.assessment.platform.service.exception.RateLimitExceededException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class RateLimitService {

    private final AppProperties props;
    private final Map<String, Deque<Instant>> buckets = new ConcurrentHashMap<>();

    public RateLimitService(AppProperties props) {
        this.props = props;
    }

    public void checkOtpRequestLimit(String key) {
        enforce(
                "otp-req:" + key,
                props.getOtp().getRateLimitMaxRequests(),
                props.getOtp().getRateLimitWindowMinutes()
        );
    }

    public void checkAuthVerifyLimit(String key) {
        enforce(
                "auth-verify:" + key,
                props.getOtp().getMaxAttempts() * 2,
                props.getOtp().getRateLimitWindowMinutes()
        );
    }

    public void checkAdminLoginLimit(String key) {
        enforce("admin-login:" + key, 10, 15);
    }

    private void enforce(String bucketKey, int maxRequests, int windowMinutes) {
        Instant now = Instant.now();
        Instant cutoff = now.minus(windowMinutes, ChronoUnit.MINUTES);
        Deque<Instant> queue = buckets.computeIfAbsent(bucketKey, k -> new ArrayDeque<>());
        synchronized (queue) {
            while (!queue.isEmpty() && queue.peekFirst().isBefore(cutoff)) {
                queue.pollFirst();
            }
            if (queue.size() >= maxRequests) {
                throw new RateLimitExceededException("Too many attempts. Please wait a few minutes before trying again.");
            }
            queue.addLast(now);
        }
    }
}

