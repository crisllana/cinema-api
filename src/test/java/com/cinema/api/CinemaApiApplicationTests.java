package com.cinema.api;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class CinemaApiApplicationTests {

    @Test
    void contextLoads_defaultConfiguration_startsWithoutErrors() {}
}
