package com.inncosa.rentals.auth.service;

import com.inncosa.rentals.auth.security.AuthenticatedUser;
import com.inncosa.rentals.shared.error.BadRequestException;
import com.inncosa.rentals.shared.error.ResourceNotFoundException;
import com.inncosa.rentals.shared.error.UnauthorizedException;
import com.inncosa.rentals.users.domain.AppUser;
import com.inncosa.rentals.shared.phone.PhoneNumber;
import com.inncosa.rentals.users.repository.AppUserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    static final int MAX_FAILED_ATTEMPTS = 5;
    static final Duration LOCK_DURATION = Duration.ofMinutes(15);
    private static final String INVALID_CREDENTIALS = "Celular o contraseña incorrectos.";

    private final AppUserRepository users;
    private final SessionService sessions;
    private final PasswordEncoder encoder;
    private final Clock clock;
    /** Checked when the phone does not exist, so both cases take about the same time. */
    private final String dummyHash;

    public AuthService(AppUserRepository users, SessionService sessions, PasswordEncoder encoder, Clock clock) {
        this.users = users;
        this.sessions = sessions;
        this.encoder = encoder;
        this.clock = clock;
        this.dummyHash = encoder.encode(SecureTokens.newToken());
    }

    /** The failed-attempt counter must be saved even though the login fails. */
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public SessionService.OpenedSession login(String rawPhone, String password) {
        String phone = PhoneNumber.normalize(rawPhone);
        Optional<AppUser> found = phone == null ? Optional.empty() : users.findByPhone(phone);
        if (found.isEmpty() || !found.get().isActive()) {
            encoder.matches(password, dummyHash);
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        AppUser user = found.get();
        Instant now = clock.instant();
        if (user.isLockedAt(now)) {
            throw new UnauthorizedException("Demasiados intentos fallidos. Intenta de nuevo en "
                    + LOCK_DURATION.toMinutes() + " minutos o pide ayuda al administrador.");
        }
        if (!encoder.matches(password, user.getPasswordHash())) {
            user.recordFailedLogin(now, MAX_FAILED_ATTEMPTS, LOCK_DURATION);
            throw new UnauthorizedException(INVALID_CREDENTIALS);
        }
        user.recordSuccessfulLogin(now);
        return sessions.open(user);
    }

    /** Replaces the password and signs out every other device. */
    @Transactional
    public AuthenticatedUser changePassword(AuthenticatedUser current, String currentPassword, String newPassword) {
        AppUser user = users.findById(current.id())
                .orElseThrow(() -> new ResourceNotFoundException("El usuario no existe."));
        if (!encoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BadRequestException("La contraseña actual no es correcta.");
        }
        if (currentPassword.equals(newPassword)) {
            throw new BadRequestException("La nueva contraseña debe ser distinta de la actual.");
        }
        PasswordPolicy.check(newPassword, user.getPhone());
        user.changePassword(encoder.encode(newPassword), clock.instant());
        sessions.closeOthers(user.getId(), current.sessionId());
        return AuthenticatedUser.of(user, current.sessionId());
    }
}
