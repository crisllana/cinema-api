package com.cinema.api.config;

import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

// Cinema settings: cinema.* properties or CINEMA_* environment variables (which take precedence)
@ConfigurationProperties("cinema")
public record CinemaProperties(
        // Time zone of the cinema: "today" and screening times are interpreted in it
        @DefaultValue("Europe/Madrid") ZoneId timeZone,
        // Largest room a manager can create: rows, and seats in each row. Set per environment
        // with CINEMA_MAX_SEAT_ROWS and CINEMA_MAX_SEATS_PER_ROW (no config file change needed);
        // the defaults apply when they are not set
        @DefaultValue("30") int maxSeatRows,
        @DefaultValue("40") int maxSeatsPerRow,
        // Minutes to clean a room after a screening, added to its end time. Set per environment
        // with CINEMA_CLEANING_MINUTES; 15 when not set
        @DefaultValue("15") int cleaningMinutes) {}
