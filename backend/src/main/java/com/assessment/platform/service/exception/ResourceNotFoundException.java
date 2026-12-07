package com.assessment.platform.service.exception;

import org.springframework.http.HttpStatus;

public class ResourceNotFoundException extends ApiException {
    public ResourceNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, "Not Found", "RESOURCE_NOT_FOUND", message);
    }
}

