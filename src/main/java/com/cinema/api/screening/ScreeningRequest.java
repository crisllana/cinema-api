package com.cinema.api.screening;

import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;

// Body of POST /screenings; startTime is in the cinema time zone
public record ScreeningRequest(
        @NotNull(message = "Movie is required") Long movieId,
        @NotNull(message = "Room is required") Long roomId,
        @NotNull(message = "Start time is required") LocalDateTime startTime,
        BigDecimal price) {}
