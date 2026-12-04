package com.ryan.personal_website_backend.shared;

import org.springframework.http.HttpStatus;

/**
 * Base type for every expected, user-facing error. The {@link GlobalExceptionHandler}
 * turns it into {@code {"error": message}} with the carried HTTP status.
 */
public abstract class ApiException extends RuntimeException {

    private final HttpStatus status;

    protected ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus status() {
        return status;
    }
}
