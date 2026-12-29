package com.cinema.api.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.SystemEnvironmentPropertySource;

class CinemaPropertiesTest {

    private final ApplicationContextRunner contextRunner =
            new ApplicationContextRunner().withUserConfiguration(PropertiesConfig.class);

    @Test
    void settings_noEnvironmentVariables_useDefaults() {
        contextRunner.run(
                context -> {
                    CinemaProperties properties = context.getBean(CinemaProperties.class);
                    assertThat(properties.maxSeatRows()).isEqualTo(30);
                    assertThat(properties.maxSeatsPerRow()).isEqualTo(40);
                    assertThat(properties.cleaningMinutes()).isEqualTo(15);
                });
    }

    @Test
    void settings_environmentVariablesSet_useThem() {
        contextRunner
                .withInitializer(
                        context ->
                                // Same kind of source Spring uses for real environment variables
                                context.getEnvironment()
                                        .getPropertySources()
                                        .addFirst(
                                                new SystemEnvironmentPropertySource(
                                                        "test-environment",
                                                        Map.of(
                                                                "CINEMA_MAX_SEAT_ROWS", "12",
                                                                "CINEMA_MAX_SEATS_PER_ROW", "15",
                                                                "CINEMA_CLEANING_MINUTES", "20"))))
                .run(
                        context -> {
                            CinemaProperties properties = context.getBean(CinemaProperties.class);
                            assertThat(properties.maxSeatRows()).isEqualTo(12);
                            assertThat(properties.maxSeatsPerRow()).isEqualTo(15);
                            assertThat(properties.cleaningMinutes()).isEqualTo(20);
                        });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableConfigurationProperties(CinemaProperties.class)
    static class PropertiesConfig {}
}
