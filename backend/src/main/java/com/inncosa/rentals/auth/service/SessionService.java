package com.inncosa.rentals.auth.service;

import com.inncosa.rentals.auth.config.AuthProperties;
import com.inncosa.rentals.auth.domain.UserSession;
import com.inncosa.rentals.auth.repository.UserSessionRepository;
import com.inncosa.rentals.auth.security.AuthenticatedUser;
import com.inncosa.rentals.users.domain.AppUser;
import com.inncosa.rentals.users.repository.AppUserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionService {
    private final UserSessionRepository sessions;
    private final AppUserRepository users;
    private final AuthProperties properties;
    private final Clock clock;

    public SessionService(UserSessionRepository sessions, AppUserRepository users, AuthProperties properties, Clock clock) {
        this.sessions = sessions;
        this.users = users;
        this.properties = properties;
        this.clock = clock;
    }

    public record OpenedSession(String token, AuthenticatedUser user) { }

    /** Starts a session and returns the raw token for the cookie. */
    @Transactional
    public OpenedSession open(AppUser user) {
        Instant now = clock.instant();
        sessions.deleteExpiredForUser(user.getId(), now);
        String token = SecureTokens.newToken();
        UserSession session = sessions.save(UserSession.open(user.getId(), SecureTokens.hash(token), now,
                now.plus(properties.sessionDuration())));
        return new OpenedSession(token, AuthenticatedUser.of(user, session.getId()));
    }

    /**
     * Resolves a cookie token. The user is read on every request, so a role change, a new password
     * or a deactivation applies at once.
     */
    @Transactional(readOnly = true)
    public Optional<AuthenticatedUser> authenticate(String token) {
        Instant now = clock.instant();
        return sessions.findByTokenHash(SecureTokens.hash(token))
                .filter(session -> !session.isExpiredAt(now))
                .flatMap(session -> users.findById(session.getUserId())
                        .filter(AppUser::isActive)
                        .map(user -> AuthenticatedUser.of(user, session.getId())));
    }

    @Transactional
    public void close(String token) {
        sessions.deleteByTokenHash(SecureTokens.hash(token));
    }

    @Transactional
    public void closeAll(UUID userId) {
        sessions.deleteAllForUser(userId);
    }

    @Transactional
    public void closeOthers(UUID userId, UUID keepSessionId) {
        sessions.deleteOthersForUser(userId, keepSessionId);
    }
}
