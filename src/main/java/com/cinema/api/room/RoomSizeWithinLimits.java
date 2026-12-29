package com.cinema.api.room;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// Rows and seats per row may not exceed the configured maximum (CinemaProperties:
// CINEMA_MAX_SEAT_ROWS / CINEMA_MAX_SEATS_PER_ROW, 30 / 40 by default).
// A class-level constraint because the limits come from configuration, not from constants.
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = RoomSizeWithinLimitsValidator.class)
public @interface RoomSizeWithinLimits {

    String message() default "Room is larger than allowed";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
