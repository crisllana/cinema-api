package com.cinema.api.error;

import org.springframework.dao.DataIntegrityViolationException;

// Tells which unique constraint a failed insert or update broke, so that a duplicate created by
// a concurrent request can be reported as a 409 instead of a 500
public final class UniqueConstraints {

    private UniqueConstraints() {}

    // MySQL names the constraint in its message: "Duplicate entry 'x' for key 'table.uk_name'"
    public static boolean isViolated(DataIntegrityViolationException ex, String constraint) {
        String message = ex.getMostSpecificCause().getMessage();
        return message != null && message.contains(constraint);
    }
}
