package com.exelynt.booking.service;

import com.exelynt.booking.dto.PageResponse;
import com.exelynt.booking.dto.ReservationRequest;
import com.exelynt.booking.dto.ReservationResponse;
import com.exelynt.booking.dto.ReservationUpdateRequest;
import com.exelynt.booking.entity.*;
import com.exelynt.booking.exception.BadRequestException;
import com.exelynt.booking.exception.ConflictException;
import com.exelynt.booking.exception.ForbiddenException;
import com.exelynt.booking.exception.ResourceNotFoundException;
import com.exelynt.booking.repository.ReservationRepository;
import com.exelynt.booking.repository.UserRepository;
import com.exelynt.booking.specification.ReservationSpecification;
import com.exelynt.booking.util.SecurityUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Business logic for Reservation management.
 *
 * Critical security design decisions:
 * 1. User identity is ALWAYS taken from the SecurityContext (JWT), never from the request body.
 * 2. USER role users can only view/access their own reservations.
 * 3. ADMIN role users have unrestricted access.
 * 4. Overlapping reservations for the same resource are rejected with 409 Conflict.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class ReservationService {

    private final ReservationRepository reservationRepository;
    private final UserRepository userRepository;
    private final ResourceService resourceService;

    // ---- Create ----

    /**
     * Creates a reservation for the currently authenticated user.
     * The userId is NEVER taken from the request — always from JWT via SecurityContext.
     */
    public ReservationResponse createReservation(ReservationRequest request) {
        // --- Get authenticated user from SecurityContext (JWT) ---
        String username = SecurityUtil.getCurrentUsername();
        User currentUser = loadUser(username);

        // --- Validate resource ---
        Resource resource = resourceService.findById(request.getResourceId());

        if (!resource.isAvailable()) {
            throw new BadRequestException(
                    "Resource '" + resource.getName() + "' is not available for booking");
        }

        // --- Validate dates ---
        if (request.getEndTime() == null || request.getStartTime() == null) {
            throw new BadRequestException("Start time and end time are required");
        }
        if (!request.getEndTime().isAfter(request.getStartTime())) {
            throw new BadRequestException("End time must be after start time");
        }

        // --- Check for overlapping reservations ---
        List<Reservation> overlapping = reservationRepository.findOverlapping(
                resource, request.getStartTime(), request.getEndTime(),
                ReservationStatus.CANCELLED);

        if (!overlapping.isEmpty()) {
            throw new ConflictException(
                    "The resource '" + resource.getName() +
                    "' is already booked during the requested time slot");
        }

        // --- Build and save reservation ---
        Reservation reservation = Reservation.builder()
                .resource(resource)
                .user(currentUser)          // From JWT — never from request body
                .startTime(request.getStartTime())
                .endTime(request.getEndTime())
                .price(request.getPrice())
                .status(ReservationStatus.PENDING)
                .build();

        return toResponse(reservationRepository.save(reservation));
    }

    // ---- Read (paginated, filtered, sorted) ----

    /**
     * Returns reservations with optional filtering, pagination, and sorting.
     * ADMIN: sees all reservations.
     * USER: sees only their own reservations.
     */
    @Transactional(readOnly = true)
    public PageResponse<ReservationResponse> getReservations(
            ReservationStatus status,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            int page,
            int size,
            String sortField,
            String sortDirection) {

        // Determine ownership constraint based on role
        User ownerFilter = resolveOwnerFilter();

        // Build sort
        Sort sort = buildSort(sortField, sortDirection);
        Pageable pageable = PageRequest.of(page, size, sort);

        // Build JPA Specification
        Specification<Reservation> spec = ReservationSpecification.buildSpec(
                status, minPrice, maxPrice, ownerFilter);

        Page<Reservation> resultPage = reservationRepository.findAll(spec, pageable);

        return toPageResponse(resultPage);
    }

    /**
     * Returns a single reservation by ID.
     * ADMIN: any reservation.
     * USER: only their own reservation; returns 403 if not owned.
     */
    @Transactional(readOnly = true)
    public ReservationResponse getReservationById(Long id) {
        Reservation reservation = findReservationById(id);
        enforceOwnership(reservation);
        return toResponse(reservation);
    }

    // ---- Update (ADMIN only) ----

    public ReservationResponse updateReservation(Long id, ReservationUpdateRequest request) {
        Reservation reservation = findReservationById(id);
        reservation.setStatus(request.getStatus());
        return toResponse(reservationRepository.save(reservation));
    }

    // ---- Delete (ADMIN only) ----

    public void deleteReservation(Long id) {
        Reservation reservation = findReservationById(id);
        reservationRepository.delete(reservation);
    }

    // ---- Internal helpers ----

    /**
     * For USER role, returns the authenticated user entity to restrict visibility.
     * For ADMIN role, returns null (no restriction).
     */
    private User resolveOwnerFilter() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            return null;
        }

        String username = SecurityUtil.getCurrentUsername();
        return loadUser(username);
    }

    /**
     * Enforces that the currently authenticated USER owns the reservation.
     * ADMIN bypasses this check.
     *
     * Design decision: return 403 Forbidden (not 404) when a USER tries to access
     * another user's reservation. This is consistent with "insufficient permissions"
     * semantics and avoids silently masking whether the reservation exists.
     */
    private void enforceOwnership(Reservation reservation) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (isAdmin) {
            return; // ADMIN can access any reservation
        }

        String username = SecurityUtil.getCurrentUsername();
        if (!reservation.getUser().getUsername().equals(username)) {
            throw new ForbiddenException(
                    "You do not have permission to access this reservation");
        }
    }

    private Reservation findReservationById(Long id) {
        return reservationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Reservation not found with id: " + id));
    }

    private User loadUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found: " + username));
    }

    private Sort buildSort(String sortField, String sortDirection) {
        if (sortField == null || sortField.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDirection)
                ? Sort.Direction.ASC : Sort.Direction.DESC;
        return Sort.by(direction, sortField);
    }

    private PageResponse<ReservationResponse> toPageResponse(Page<Reservation> page) {
        List<ReservationResponse> content = page.getContent().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());

        return PageResponse.<ReservationResponse>builder()
                .content(content)
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }

    private ReservationResponse toResponse(Reservation reservation) {
        return ReservationResponse.builder()
                .id(reservation.getId())
                .resourceId(reservation.getResource().getId())
                .resourceName(reservation.getResource().getName())
                .userId(reservation.getUser().getId())
                .username(reservation.getUser().getUsername())
                .startTime(reservation.getStartTime())
                .endTime(reservation.getEndTime())
                .price(reservation.getPrice())
                .status(reservation.getStatus())
                .createdAt(reservation.getCreatedAt())
                .build();
    }
}
