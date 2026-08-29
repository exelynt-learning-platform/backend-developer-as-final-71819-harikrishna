package com.exelynt.booking.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Request body for POST /reservations.
 *
 * SECURITY NOTE: There is intentionally NO userId field here.
 * The user identity is always taken from the JWT via SecurityContext.
 * This prevents USER clients from impersonating other users.
 *
 * ADMIN may use PUT /reservations/{id} to update status separately.
 */
@Data
public class ReservationRequest {

    @NotNull(message = "Resource ID is required")
    private Long resourceId;

    @NotNull(message = "Start time is required")
    private LocalDateTime startTime;

    @NotNull(message = "End time is required")
    private LocalDateTime endTime;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.01", message = "Price must be greater than 0")
    private BigDecimal price;
}
