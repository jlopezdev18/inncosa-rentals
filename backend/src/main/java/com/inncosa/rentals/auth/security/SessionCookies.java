package com.inncosa.rentals.auth.security;

import com.inncosa.rentals.auth.config.AuthProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/**
 * The session token travels only in an HttpOnly cookie, so page scripts cannot read it.
 * SameSite=Lax keeps other sites from sending it with their requests, which is what stops CSRF here.
 */
@Component
public class SessionCookies {
    public static final String NAME = "inncosa_session";
    private static final String PATH = "/api";

    private final AuthProperties properties;

    public SessionCookies(AuthProperties properties) { this.properties = properties; }

    public String read(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return null;
        for (Cookie cookie : cookies) {
            if (NAME.equals(cookie.getName()) && cookie.getValue() != null && !cookie.getValue().isBlank()) {
                return cookie.getValue();
            }
        }
        return null;
    }

    public String issue(String token) {
        return build(token, properties.sessionDuration()).toString();
    }

    public String clear() {
        return build("", Duration.ZERO).toString();
    }

    private ResponseCookie build(String value, Duration maxAge) {
        return ResponseCookie.from(NAME, value).httpOnly(true).secure(properties.cookieSecure())
                .sameSite("Lax").path(PATH).maxAge(maxAge).build();
    }
}
