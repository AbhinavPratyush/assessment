package com.assessment.platform.service.exception;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
    private final HttpStatus status;
    private final String title;
    private final String code;

    public ApiException(HttpStatus status, String title, String code, String message) {
        super(message);
        this.status = status;
        this.title = title;
        this.code = code;
    }

    public HttpStatus getStatus() { return status; }
    public String getTitle() { return title; }
    public String getCode() { return code; }
}

