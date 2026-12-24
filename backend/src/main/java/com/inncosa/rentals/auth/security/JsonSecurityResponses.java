package com.inncosa.rentals.auth.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

/** 401 and 403 answers in the same JSON shape as RestExceptionHandler, so the frontend reads one format. */
public final class JsonSecurityResponses {
    private JsonSecurityResponses() { }

    public static AuthenticationEntryPoint unauthorized(Clock clock) {
        return (request, response, exception) -> write(response, request, clock, HttpStatus.UNAUTHORIZED,
                "Tu sesión terminó. Vuelve a iniciar sesión.");
    }

    public static AccessDeniedHandler forbidden(Clock clock) {
        return (request, response, exception) -> {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            boolean pendingPassword = authentication != null && authentication.getAuthorities().stream()
                    .anyMatch(authority -> AuthenticatedUser.PASSWORD_CHANGE_REQUIRED.equals(authority.getAuthority()));
            write(response, request, clock, HttpStatus.FORBIDDEN, pendingPassword
                    ? "Debes cambiar tu contraseña temporal antes de continuar."
                    : "No tienes permiso para realizar esta operación.");
        };
    }

    private static void write(HttpServletResponse response, HttpServletRequest request, Clock clock,
            HttpStatus status, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"status\":" + status.value()
                + ",\"error\":\"" + status.getReasonPhrase()
                + "\",\"message\":\"" + escape(message)
                + "\",\"path\":\"" + escape(request.getRequestURI())
                + "\",\"timestamp\":\"" + clock.instant() + "\"}");
    }

    private static String escape(String value) {
        StringBuilder escaped = new StringBuilder(value.length());
        for (char c : value.toCharArray()) {
            if (c == '"' || c == '\\') escaped.append('\\').append(c);
            else if (c < 0x20) escaped.append(String.format("\\u%04x", (int) c));
            else escaped.append(c);
        }
        return escaped.toString();
    }
}
