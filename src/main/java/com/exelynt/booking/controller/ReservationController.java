package com.exelynt.booking.controller;

import com.exelynt.booking.dto.PageResponse;
import com.exelynt.booking.dto.ReservationRequest;
import com.exelynt.booking.dto.ReservationResponse;
import com.exelynt.booking.dto.ReservationUpdateRequest;
import com.exelynt.booking.entity.ReservationStatus;
import com.exelynt.booking.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

/**
 * Reservation management endpoints.
 *
 * Access control (enforced in SecurityConfig + service layer):
 * POST   /reservations      — ADMIN + USER
 * GET    /reservations      — ADMIN (all), USER (own only)
 * GET    /reservations/{id} — ADMIN (any), USER (own only)
 * PUT    /reservations/{id} — ADMIN only
 * DELETE /reservations/{id} — ADMIN only
 */
@RestController
@RequestMapping("/reservations")
@RequiredArgsConstructor
@Tag(name = "Reservations", description = "Manage resource bookings")
@SecurityRequirement(name = "bearerAuth")
public class ReservationController {

    private final ReservationService reservationService;

    @PostMapping
    @Operation(
        summary = "Create reservation",
        description = "ADMIN and USER. User identity comes from JWT — no userId in request body."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Reservation created"),
        @ApiResponse(responseCode = "400", description = "Validation error or invalid dates"),
        @ApiResponse(responseCode = "401", description = "Unauthorized"),
        @ApiResponse(responseCode = "409", description = "Booking conflict — time slot already taken")
    })
    public ResponseEntity<ReservationResponse> createReservation(
            @Valid @RequestBody ReservationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(reservationService.createReservation(request));
    }

    @GetMapping
    @Operation(
        summary = "List reservations",
        description = "ADMIN sees all. USER sees only own. Supports filtering, pagination, and sorting."
    )
    @ApiResponse(responseCode = "200", description = "Paginated reservation list")
    public ResponseEntity<PageResponse<ReservationResponse>> getReservations(
            @Parameter(description = "Filter by status: PENDING, CONFIRMED, CANCELLED")
            @RequestParam(required = false) ReservationStatus status,

            @Parameter(description = "Minimum price (inclusive)")
            @RequestParam(required = false) BigDecimal minPrice,

            @Parameter(description = "Maximum price (inclusive)")
            @RequestParam(required = false) BigDecimal maxPrice,

            @Parameter(description = "Page number (0-indexed, default 0)")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size (default 10)")
            @RequestParam(defaultValue = "10") int size,

            @Parameter(description = "Sort field (e.g. price, createdAt, startTime)")
            @RequestParam(required = false) String sort,

            @Parameter(description = "Sort direction: asc or desc (default desc)")
            @RequestParam(defaultValue = "desc") String direction) {

        return ResponseEntity.ok(reservationService.getReservations(
                status, minPrice, maxPrice, page, size, sort, direction));
    }

    @GetMapping("/{id}")
    @Operation(
        summary = "Get reservation by ID",
        description = "ADMIN can access any. USER can access only own (returns 403 otherwise)."
    )
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Reservation found"),
        @ApiResponse(responseCode = "403", description = "Forbidden — not your reservation"),
        @ApiResponse(responseCode = "404", description = "Reservation not found")
    })
    public ResponseEntity<ReservationResponse> getReservationById(@PathVariable Long id) {
        return ResponseEntity.ok(reservationService.getReservationById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update reservation", description = "ADMIN only — update reservation status")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Reservation updated"),
        @ApiResponse(responseCode = "400", description = "Validation error"),
        @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN only"),
        @ApiResponse(responseCode = "404", description = "Reservation not found")
    })
    public ResponseEntity<ReservationResponse> updateReservation(
            @PathVariable Long id,
            @Valid @RequestBody ReservationUpdateRequest request) {
        return ResponseEntity.ok(reservationService.updateReservation(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete reservation", description = "ADMIN only")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Reservation deleted"),
        @ApiResponse(responseCode = "403", description = "Forbidden — ADMIN only"),
        @ApiResponse(responseCode = "404", description = "Reservation not found")
    })
    public ResponseEntity<Void> deleteReservation(@PathVariable Long id) {
        reservationService.deleteReservation(id);
        return ResponseEntity.noContent().build();
    }
}
