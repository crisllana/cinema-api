package com.cinema.api.screening;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDateTime;

// Body of POST /screenings; startTime is in the cinema time zone
public record ScreeningRequest(
        @NotNull(message = "Movie is required") Long movieId,
        @NotNull(message = "Room is required") Long roomId,
        @NotNull(message = "Start time is required") LocalDateTime startTime,
        // At most 2 decimals, like the DECIMAL(10, 2) column, so nothing is rounded silently
        @NotNull(message = "Price is required")
                @Positive(message = "Price must be positive")
                @Digits(
                        integer = 8,
                        fraction = 2,
                        message = "Price must have at most 8 digits and 2 decimals")
                BigDecimal price) {}
