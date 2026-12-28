package com.cinema.api.config;

import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

// Cinema settings under the "cinema." prefix in application.properties
@ConfigurationProperties("cinema")
public record CinemaProperties(
        // Time zone of the cinema: "today" and screening times are interpreted in it
        @DefaultValue("Europe/Madrid") ZoneId timeZone,
        // Largest room a manager can create: rows, and seats in each row
        @DefaultValue("30") int maxSeatRows,
        @DefaultValue("40") int maxSeatsPerRow) {}
