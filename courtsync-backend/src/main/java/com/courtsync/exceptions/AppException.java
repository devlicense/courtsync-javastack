package com.courtsync.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Domain exception carrying an HTTP status — caught by GlobalExceptionHandler.
 */
@Getter
public class AppException extends RuntimeException {
    private final HttpStatus status;

    public AppException(String message, HttpStatus status) {
        super(message);
        this.status = status;
    }

    public AppException(String message) {
        this(message, HttpStatus.BAD_REQUEST);
    }
}
