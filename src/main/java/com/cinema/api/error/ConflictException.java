package com.cinema.api.error;

// Base class for requests that clash with existing data (duplicates, overlaps...), mapped to 409
// by GlobalExceptionHandler
public abstract class ConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    protected ConflictException(String message) {
        super(message);
    }
}
