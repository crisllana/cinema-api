package com.cinema.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Title and description shown in Swagger UI and in /v3/api-docs
@Configuration(proxyBeanMethods = false)
public class OpenApiConfig {

    @Bean
    OpenAPI cinemaOpenApi() {
        return new OpenAPI()
                .info(
                        new Info()
                                .title("Cinema API")
                                .version("v1")
                                .description(
                                        "Billboard, screenings, seat maps and ticket purchases"));
    }
}
