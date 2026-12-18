package com.cinema.api.config;

import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Single source of "now" for the whole app; tests replace it with Clock.fixed
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(CinemaProperties.class)
public class ClockConfig {

    @Bean
    Clock clock(CinemaProperties properties) {
        return Clock.system(properties.timeZone());
    }
}
