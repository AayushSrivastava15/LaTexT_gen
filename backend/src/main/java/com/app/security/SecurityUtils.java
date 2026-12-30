package com.app.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;

public final class SecurityUtils {

    private SecurityUtils() {}

    public static String getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new AccessDeniedException("Authentication is required");
        }
        Object principal = auth.getPrincipal();
        if (principal instanceof AuthenticatedUser user && user.uid() != null && !user.uid().isBlank()) {
            return user.uid();
        }
        if (principal instanceof UserDetails userDetails && userDetails.getUsername() != null && !userDetails.getUsername().isBlank()) {
            return userDetails.getUsername();
        }
        if (principal instanceof String str && !str.isBlank() && !"anonymousUser".equals(str)) {
            return str;
        }
        String name = auth.getName();
        if (name != null && !name.isBlank() && !"anonymousUser".equals(name)) {
            return name;
        }
        throw new AccessDeniedException("Authenticated principal does not contain a valid user ID");
    }

    public static AuthenticatedUser getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AuthenticatedUser user) {
            return user;
        }
        String uid = getCurrentUserId();
        return new AuthenticatedUser(uid, null, false);
    }
}
