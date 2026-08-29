package com.exelynt.booking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Resource Booking System — Exelynt Assignment
 *
 * Entry point for the Spring Boot application.
 *
 * Start with required environment variables:
 *   DB_URL      = jdbc:mysql://localhost:3306/resource_booking
 *   DB_USERNAME = <your-db-username>
 *   DB_PASSWORD = <your-db-password>
 *   JWT_SECRET  = <strong-secret-key>
 *
 * Swagger UI: http://localhost:8080/swagger-ui.html
 */
@SpringBootApplication
public class BookingApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookingApplication.class, args);
    }
}
