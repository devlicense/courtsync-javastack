package com.courtsync.security;

import com.courtsync.exceptions.AppException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Helper for places where we prefer to check auth imperatively instead of
 * via @PreAuthorize — e.g. controllers that need the principal id anyway.
 */
@Component
public class RoleGuard {

    public UserPrincipal currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            throw new AppException("Not authenticated", HttpStatus.UNAUTHORIZED);
        }
        return principal;
    }

    public String currentUserId() {
        return currentUser().getId();
    }

    public void requireRole(String... roles) {
        String role = currentUser().getRole();
        for (String r : roles) {
            if (r.equalsIgnoreCase(role)) return;
        }
        throw new AppException("Not authorized for this action", HttpStatus.FORBIDDEN);
    }

    public boolean hasRole(String role) {
        try {
            return role.equalsIgnoreCase(currentUser().getRole());
        } catch (AppException e) {
            return false;
        }
    }
}
