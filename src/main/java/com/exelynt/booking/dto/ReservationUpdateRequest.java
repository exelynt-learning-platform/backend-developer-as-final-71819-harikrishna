package com.exelynt.booking.dto;

import com.exelynt.booking.entity.ReservationStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Request body for PUT /reservations/{id} — ADMIN only.
 * Allows updating the reservation status.
 */
@Data
public class ReservationUpdateRequest {

    @NotNull(message = "Status is required")
    private ReservationStatus status;
}
