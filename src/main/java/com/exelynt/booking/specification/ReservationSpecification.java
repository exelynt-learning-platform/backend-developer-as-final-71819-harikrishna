package com.exelynt.booking.specification;

import com.exelynt.booking.entity.Reservation;
import com.exelynt.booking.entity.ReservationStatus;
import com.exelynt.booking.entity.User;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * JPA Specifications for dynamic, type-safe reservation filtering.
 * Supports: status, minPrice, maxPrice, and user ownership.
 * Never uses raw SQL strings.
 */
public class ReservationSpecification {

    private ReservationSpecification() {
        // Utility class
    }

    /**
     * Builds a composite Specification from the given filter parameters.
     * When user is non-null, restricts results to reservations owned by that user.
     *
     * @param status    optional status filter
     * @param minPrice  optional minimum price (inclusive)
     * @param maxPrice  optional maximum price (inclusive)
     * @param user      non-null for USER role (owns-only), null for ADMIN (all)
     */
    public static Specification<Reservation> buildSpec(
            ReservationStatus status,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            User user) {

        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Ownership restriction — only applied for USER role
            if (user != null) {
                predicates.add(cb.equal(root.get("user"), user));
            }

            // Status filter
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            // Minimum price filter
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
            }

            // Maximum price filter
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
