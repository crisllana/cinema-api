package com.cinema.api.config;

import java.time.ZoneId;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

// Cinema settings under the "cinema." prefix in application.properties
@ConfigurationProperties("cinema")
public record CinemaProperties(
        // Time zone of the cinema: "today" and screening times are interpreted in it
        @DefaultValue("Europe/Madrid") ZoneId timeZone) {}
