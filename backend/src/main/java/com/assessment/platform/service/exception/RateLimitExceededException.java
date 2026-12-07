package com.assessment.platform.service.exception;

import org.springframework.http.HttpStatus;

public class RateLimitExceededException extends ApiException {
    public RateLimitExceededException(String message) {
        super(HttpStatus.TOO_MANY_REQUESTS, "Too Many Requests", "RATE_LIMIT_EXCEEDED", message);
    }
}

