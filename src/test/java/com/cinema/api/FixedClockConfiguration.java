package com.cinema.api;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

// Fixed Clock for slice tests (e.g. @WebMvcTest) that need "now" to be predictable
@TestConfiguration(proxyBeanMethods = false)
public class FixedClockConfiguration {

    public static final ZoneId ZONE = ZoneId.of("Europe/Madrid");

    // 2026-12-18 18:00 in Madrid
    public static final Instant NOW = Instant.parse("2026-12-18T17:00:00Z");

    @Bean
    Clock clock() {
        return Clock.fixed(NOW, ZONE);
    }
}
