package com.zeref.mapofreddit.common.exception;

public class ValidationException extends RuntimeException {

    public ValidationException(String message) {
        super(message);
    }

    public ValidationException(String field, String message) {
        super(String.format("Validation error for field '%s': %s", field, message));
    }
}
