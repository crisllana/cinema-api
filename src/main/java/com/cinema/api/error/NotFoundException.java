package com.cinema.api.error;

// Base class for "resource does not exist" errors, mapped to 404 by GlobalExceptionHandler
public abstract class NotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    protected NotFoundException(String message) {
        super(message);
    }
}
