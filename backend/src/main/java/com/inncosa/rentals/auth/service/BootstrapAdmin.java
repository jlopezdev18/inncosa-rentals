package com.inncosa.rentals.auth.service;

import com.inncosa.rentals.auth.config.AuthProperties;
import com.inncosa.rentals.users.domain.AppUser;
import com.inncosa.rentals.shared.phone.PhoneNumber;
import com.inncosa.rentals.users.domain.UserRole;
import com.inncosa.rentals.users.repository.AppUserRepository;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Creates the first admin from app.auth.bootstrap-admin.* while no user exists yet.
 * Its password is temporary: the app asks to replace it on the first login.
 */
@Component
public class BootstrapAdmin implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(BootstrapAdmin.class);

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final AuthProperties properties;
    private final Clock clock;

    public BootstrapAdmin(AppUserRepository users, PasswordEncoder encoder, AuthProperties properties, Clock clock) {
        this.users = users;
        this.encoder = encoder;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        AuthProperties.BootstrapAdmin admin = properties.bootstrapAdmin();
        if (users.count() > 0) return;
        if (!admin.configured()) {
            log.warn("No hay usuarios. Define app.auth.bootstrap-admin.phone y .password para crear el primer administrador.");
            return;
        }
        String phone = PhoneNumber.normalize(admin.phone());
        if (phone == null) throw new IllegalStateException("app.auth.bootstrap-admin.phone debe tener 8 dígitos");
        if (admin.email() == null || admin.email().isBlank()) {
            throw new IllegalStateException("app.auth.bootstrap-admin.email es obligatorio: el administrador recupera su contraseña por correo");
        }
        String name = admin.name() == null || admin.name().isBlank() ? "Administrador" : admin.name().trim();
        users.save(AppUser.create(name, phone, admin.email().trim(), UserRole.SUPERADMIN, encoder.encode(admin.password()),
                clock.instant(), "system"));
        log.info("Superadministrador inicial creado con el celular {}", PhoneNumber.format(phone));
    }
}
