package com.exelynt.booking;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Basic context load test — verifies the Spring application context starts correctly.
 * Uses H2 in-memory database (configured in src/test/resources/application.properties).
 */
@SpringBootTest
class BookingApplicationTests {

    @Test
    void contextLoads() {
        // Verifies the Spring Boot application context loads without errors
    }
}
