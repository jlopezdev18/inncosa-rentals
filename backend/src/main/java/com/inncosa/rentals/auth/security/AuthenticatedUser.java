package com.inncosa.rentals.auth.security;

import com.inncosa.rentals.users.domain.AppUser;
import com.inncosa.rentals.users.domain.Permission;
import com.inncosa.rentals.users.domain.UserRole;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.core.AuthenticatedPrincipal;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/**
 * The logged-in user. Its name is what audit columns record as the actor. Loaded on every request,
 * so a change of role or permissions applies on the user's next request.
 */
public record AuthenticatedUser(UUID id, UUID sessionId, String name, String phone, String email,
        UserRole role, Set<Permission> permissions, boolean mustChangePassword) implements AuthenticatedPrincipal {

    /** Granted instead of a role until the temporary password is replaced. */
    public static final String PASSWORD_CHANGE_REQUIRED = "PASSWORD_CHANGE_REQUIRED";

    public static AuthenticatedUser of(AppUser user, UUID sessionId) {
        return new AuthenticatedUser(user.getId(), sessionId, user.getName(), user.getPhone(), user.getEmail(),
                user.getRole(), Set.copyOf(user.getEffectivePermissions()), user.isMustChangePassword());
    }

    @Override
    public String getName() { return name; }

    public List<GrantedAuthority> authorities() {
        if (mustChangePassword) return List.of(new SimpleGrantedAuthority(PASSWORD_CHANGE_REQUIRED));
        return authoritiesFor(role, permissions);
    }

    /** ROLE_ plus one PERM_ authority per permission; SecurityConfig checks the PERM_ ones. */
    public static List<GrantedAuthority> authoritiesFor(UserRole role, Set<Permission> permissions) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + role.name()));
        permissions.forEach(permission -> authorities.add(new SimpleGrantedAuthority(permission.authority())));
        return authorities;
    }
}
