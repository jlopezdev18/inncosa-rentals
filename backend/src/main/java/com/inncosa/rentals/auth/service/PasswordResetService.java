package com.inncosa.rentals.auth.service;

import com.inncosa.rentals.auth.config.AuthProperties;
import com.inncosa.rentals.auth.domain.PasswordResetToken;
import com.inncosa.rentals.auth.repository.PasswordResetTokenRepository;
import com.inncosa.rentals.shared.error.BadRequestException;
import com.inncosa.rentals.users.domain.AppUser;
import com.inncosa.rentals.shared.phone.PhoneNumber;
import com.inncosa.rentals.users.repository.AppUserRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.util.UriComponentsBuilder;

/** "Olvidé mi contraseña" by email, for users that have one registered (always the admins). */
@Service
public class PasswordResetService {
    private static final Logger log = LoggerFactory.getLogger(PasswordResetService.class);
    static final Duration LINK_VALIDITY = Duration.ofMinutes(30);
    /** One email every few minutes per user, so the form cannot be used to flood an inbox. */
    static final Duration RESEND_INTERVAL = Duration.ofMinutes(2);
    private static final String INVALID_LINK = "El enlace no es válido o ya venció. Pide uno nuevo.";

    private final AppUserRepository users;
    private final PasswordResetTokenRepository tokens;
    private final SessionService sessions;
    private final PasswordResetMailer mailer;
    private final PasswordEncoder encoder;
    private final AuthProperties properties;
    private final Clock clock;

    public PasswordResetService(AppUserRepository users, PasswordResetTokenRepository tokens, SessionService sessions,
            PasswordResetMailer mailer, PasswordEncoder encoder, AuthProperties properties, Clock clock) {
        this.users = users;
        this.tokens = tokens;
        this.sessions = sessions;
        this.mailer = mailer;
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    /** Always succeeds from the caller's point of view, so the form does not reveal which phones exist. */
    @Transactional
    public void request(String rawPhone) {
        String phone = PhoneNumber.normalize(rawPhone);
        Optional<AppUser> found = phone == null ? Optional.empty() : users.findByPhone(phone);
        if (found.isEmpty() || !found.get().isActive() || found.get().getEmail() == null) {
            log.info("Solicitud de restablecimiento sin usuario activo con correo");
            return;
        }
        AppUser user = found.get();
        Instant now = clock.instant();
        if (tokens.existsByUserIdAndCreatedAtAfter(user.getId(), now.minus(RESEND_INTERVAL))) return;

        tokens.deleteAllForUser(user.getId());
        String token = SecureTokens.newToken();
        tokens.save(PasswordResetToken.issue(user.getId(), SecureTokens.hash(token), now, now.plus(LINK_VALIDITY)));
        String link = UriComponentsBuilder.fromUriString(properties.publicUrl())
                .path("/reset-password").queryParam("token", token).build().toUriString();
        mailer.send(user, link, LINK_VALIDITY.toMinutes());
    }

    /** Sets the new password, spends the link and signs the user out everywhere. */
    @Transactional
    public void confirm(String token, String newPassword) {
        Instant now = clock.instant();
        PasswordResetToken reset = tokens.findByTokenHash(SecureTokens.hash(token))
                .filter(candidate -> candidate.isUsableAt(now))
                .orElseThrow(() -> new BadRequestException(INVALID_LINK));
        AppUser user = users.findById(reset.getUserId()).filter(AppUser::isActive)
                .orElseThrow(() -> new BadRequestException(INVALID_LINK));
        PasswordPolicy.check(newPassword, user.getPhone());
        user.changePassword(encoder.encode(newPassword), now);
        reset.markUsed(now);
        sessions.closeAll(user.getId());
    }
}
