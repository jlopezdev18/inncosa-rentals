package com.inncosa.rentals.users.service;

import com.inncosa.rentals.auth.security.AuthenticatedUser;
import com.inncosa.rentals.auth.service.SecureTokens;
import com.inncosa.rentals.auth.service.SessionService;
import com.inncosa.rentals.shared.error.BadRequestException;
import com.inncosa.rentals.shared.error.ConflictException;
import com.inncosa.rentals.shared.error.ForbiddenException;
import com.inncosa.rentals.shared.error.ResourceNotFoundException;
import com.inncosa.rentals.users.domain.AppUser;
import com.inncosa.rentals.shared.phone.PhoneNumber;
import com.inncosa.rentals.users.domain.UserRole;
import com.inncosa.rentals.users.dto.UserDtos.UserRequest;
import com.inncosa.rentals.users.dto.UserDtos.UserResponse;
import com.inncosa.rentals.users.dto.UserDtos.UserWithTemporaryPassword;
import com.inncosa.rentals.users.repository.AppUserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * User management for SUPERADMIN and ADMIN. An admin only manages USER accounts and their permissions;
 * the superadmin also manages admins. Nobody can deactivate, demote or reset themselves, so there is
 * always an active superadmin left to manage the rest.
 */
@Service
public class UserAdminService {
    private final AppUserRepository users;
    private final SessionService sessions;
    private final PasswordEncoder encoder;
    private final Clock clock;

    public UserAdminService(AppUserRepository users, SessionService sessions, PasswordEncoder encoder, Clock clock) {
        this.users = users;
        this.sessions = sessions;
        this.encoder = encoder;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        Instant now = clock.instant();
        return users.findAllByOrderByActiveDescNameAsc().stream().map(user -> UserResponse.of(user, now)).toList();
    }

    @Transactional
    public UserWithTemporaryPassword create(UserRequest request, AuthenticatedUser actor) {
        String phone = requirePhone(request.phone());
        requireCanManage(actor, request.role());
        if (users.existsByPhone(phone)) throw new ConflictException("Ya existe un usuario con ese celular.");
        requireEmailForAdmin(request);
        String temporary = SecureTokens.temporaryPassword();
        Instant now = clock.instant();
        AppUser user = users.save(AppUser.create(request.name(), phone, request.email(), request.role(),
                request.permissions(), encoder.encode(temporary), now, actor.name()));
        return new UserWithTemporaryPassword(UserResponse.of(user, now), temporary);
    }

    @Transactional
    public UserResponse update(UUID id, UserRequest request, AuthenticatedUser actor) {
        AppUser user = find(id);
        boolean self = id.equals(actor.id());
        if (!self) {
            requireCanManage(actor, user.getRole());
            requireCanManage(actor, request.role());
        } else if (request.role() != user.getRole()) {
            throw new BadRequestException("No puedes cambiar tu propio rol.");
        }
        String phone = requirePhone(request.phone());
        if (users.existsByPhoneAndIdNot(phone, id)) throw new ConflictException("Ya existe un usuario con ese celular.");
        requireEmailForAdmin(request);
        Instant now = clock.instant();
        // Self is always an admin here, and admin roles keep no granted permissions.
        user.updateDetails(request.name(), phone, request.email(), request.role(), request.permissions(), now,
                actor.name());
        return UserResponse.of(user, now);
    }

    @Transactional
    public UserResponse deactivate(UUID id, AuthenticatedUser actor) {
        if (id.equals(actor.id())) throw new BadRequestException("No puedes desactivar tu propio usuario.");
        AppUser user = findManageable(id, actor);
        Instant now = clock.instant();
        user.deactivate(now, actor.name());
        sessions.closeAll(id);
        return UserResponse.of(user, now);
    }

    @Transactional
    public UserResponse activate(UUID id, AuthenticatedUser actor) {
        AppUser user = findManageable(id, actor);
        Instant now = clock.instant();
        user.activate(now, actor.name());
        return UserResponse.of(user, now);
    }

    /** Gives a forgotten-password user a new temporary password and signs them out everywhere. */
    @Transactional
    public UserWithTemporaryPassword resetPassword(UUID id, AuthenticatedUser actor) {
        if (id.equals(actor.id())) {
            throw new BadRequestException("Para tu propia contraseña usa \"Cambiar contraseña\".");
        }
        AppUser user = findManageable(id, actor);
        String temporary = SecureTokens.temporaryPassword();
        Instant now = clock.instant();
        user.assignTemporaryPassword(encoder.encode(temporary), now, actor.name());
        sessions.closeAll(id);
        return new UserWithTemporaryPassword(UserResponse.of(user, now), temporary);
    }

    @Transactional(readOnly = true)
    public UserResponse get(UUID id) {
        return UserResponse.of(find(id), clock.instant());
    }

    private AppUser find(UUID id) {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("El usuario no existe."));
    }

    private AppUser findManageable(UUID id, AuthenticatedUser actor) {
        AppUser user = find(id);
        requireCanManage(actor, user.getRole());
        return user;
    }

    private static void requireCanManage(AuthenticatedUser actor, UserRole target) {
        if (actor.role().canManage(target)) return;
        throw new ForbiddenException(target == UserRole.USER
                ? "No tienes permiso para gestionar usuarios."
                : "Solo el superadministrador gestiona administradores.");
    }

    private static String requirePhone(String raw) {
        String phone = PhoneNumber.normalize(raw);
        if (phone == null) throw new BadRequestException("El celular debe tener 8 dígitos, por ejemplo 9999-9999.");
        return phone;
    }

    private static void requireEmailForAdmin(UserRequest request) {
        if (request.role().requiresEmail() && request.email() == null) {
            throw new BadRequestException("Un administrador necesita correo para poder recuperar su contraseña.");
        }
    }
}
