package com.cinema.api.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

class ClockConfigTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner().withUserConfiguration(ClockConfig.class);

    @Test
    void clock_timeZoneNotSet_usesEuropeMadrid() {
        contextRunner.run(
                context ->
                        assertThat(context.getBean(Clock.class).getZone())
                                .isEqualTo(ZoneId.of("Europe/Madrid")));
    }

    @Test
    void clock_timeZoneSet_usesConfiguredZone() {
        contextRunner
                .withPropertyValues("cinema.time-zone=America/New_York")
                .run(
                        context ->
                                assertThat(context.getBean(Clock.class).getZone())
                                        .isEqualTo(ZoneId.of("America/New_York")));
    }

    @Test
    void clock_invalidTimeZone_failsToStart() {
        contextRunner
                .withPropertyValues("cinema.time-zone=Mars/Olympus")
                .run(context -> assertThat(context).hasFailed());
    }
}
