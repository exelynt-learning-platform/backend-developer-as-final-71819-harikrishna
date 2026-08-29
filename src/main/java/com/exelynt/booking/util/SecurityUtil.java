package com.exelynt.booking.util;

import com.exelynt.booking.exception.UnauthorizedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Utility for extracting the authenticated principal from the SecurityContext.
 * This is the single source of truth for identifying the current user.
 * Business logic must use this rather than trusting any userId from the request body.
 */
public class SecurityUtil {

    private SecurityUtil() {
        // Utility class — not instantiable
    }

    /**
     * Returns the username of the currently authenticated user.
     * Throws UnauthorizedException if there is no authenticated principal.
     */
    public static String getCurrentUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() ||
                "anonymousUser".equals(authentication.getPrincipal())) {
            throw new UnauthorizedException("No authenticated user found");
        }
        return authentication.getName();
    }
}
