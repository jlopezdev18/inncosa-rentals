package com.inncosa.rentals.auth.security;

import com.inncosa.rentals.shared.error.UnauthorizedException;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {
    private CurrentUser() { }

    /** The user of the current request; fails with 401 when the request has no login session. */
    public static AuthenticatedUser require() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) return user;
        throw new UnauthorizedException("Tu sesión terminó. Vuelve a iniciar sesión.");
    }
}
