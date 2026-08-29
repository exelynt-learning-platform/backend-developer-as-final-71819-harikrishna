package com.exelynt.booking.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI / Swagger UI configuration.
 *
 * Configures:
 * - API title, description, and version
 * - JWT Bearer authentication scheme
 *
 * Swagger UI: http://localhost:8080/swagger-ui.html
 * OpenAPI JSON: http://localhost:8080/api-docs
 */
@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "Resource Booking API",
        description = "RESTful Resource Booking System — Exelynt Assignment. " +
                      "Login with POST /auth/login to obtain a JWT, then click 'Authorize' " +
                      "and enter: Bearer <your-token>",
        version = "1.0.0",
        contact = @Contact(name = "Exelynt Assessment")
    )
)
@SecurityScheme(
    name = "bearerAuth",
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT",
    description = "Enter the JWT token obtained from POST /auth/login. " +
                  "Format: Bearer <token>"
)
public class OpenApiConfig {
}
