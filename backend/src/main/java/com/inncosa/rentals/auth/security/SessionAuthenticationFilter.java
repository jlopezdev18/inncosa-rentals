package com.inncosa.rentals.auth.security;

import com.inncosa.rentals.auth.service.SessionService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.web.filter.OncePerRequestFilter;

/** Reads the session cookie and, when it names a live session of an active user, logs that user in for the request. */
public class SessionAuthenticationFilter extends OncePerRequestFilter {
    private final SessionService sessions;
    private final SessionCookies cookies;
    private final SecurityContextHolderStrategy strategy = SecurityContextHolder.getContextHolderStrategy();

    public SessionAuthenticationFilter(SessionService sessions, SessionCookies cookies) {
        this.sessions = sessions;
        this.cookies = cookies;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = cookies.read(request);
        if (token != null && !isAuthenticated()) {
            sessions.authenticate(token).ifPresent(user -> {
                var context = strategy.createEmptyContext();
                context.setAuthentication(UsernamePasswordAuthenticationToken.authenticated(user, null, user.authorities()));
                strategy.setContext(context);
            });
        }
        chain.doFilter(request, response);
    }

    private boolean isAuthenticated() {
        var current = strategy.getContext().getAuthentication();
        return current != null && current.isAuthenticated();
    }
}
