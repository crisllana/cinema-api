package com.cinema.api.room;

import com.cinema.api.config.CinemaProperties;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

// Spring creates this validator, so it can receive the configured limits
public class RoomSizeWithinLimitsValidator
        implements ConstraintValidator<RoomSizeWithinLimits, RoomRequest> {

    private final CinemaProperties properties;

    public RoomSizeWithinLimitsValidator(CinemaProperties properties) {
        this.properties = properties;
    }

    @Override
    public boolean isValid(RoomRequest request, ConstraintValidatorContext context) {
        if (request == null) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        boolean valid = true;
        // Missing values are reported by @NotNull on the fields
        if (request.seatRows() != null && request.seatRows() > properties.maxSeatRows()) {
            reject(context, "seatRows", "Rows must be at most " + properties.maxSeatRows());
            valid = false;
        }
        if (request.seatsPerRow() != null && request.seatsPerRow() > properties.maxSeatsPerRow()) {
            reject(
                    context,
                    "seatsPerRow",
                    "Seats per row must be at most " + properties.maxSeatsPerRow());
            valid = false;
        }
        return valid;
    }

    // Reported on the field, so it appears in ApiError.details like any other field error
    private static void reject(ConstraintValidatorContext context, String field, String message) {
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode(field)
                .addConstraintViolation();
    }
}
