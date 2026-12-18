package com.cinema.api.error;

// Base class for valid requests that break a business rule (screening in the past, inactive
// movie, seat outside the room...), mapped to 422 by GlobalExceptionHandler
public abstract class BusinessRuleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    protected BusinessRuleException(String message) {
        super(message);
    }
}
