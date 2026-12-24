package com.inncosa.rentals.users.dto;

import com.inncosa.rentals.users.domain.AppUser;
import com.inncosa.rentals.shared.phone.PhoneNumber;
import com.inncosa.rentals.users.domain.Permission;
import com.inncosa.rentals.users.domain.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class UserDtos {
    private UserDtos() { }

    public record UserRequest(
            @NotBlank(message = "El nombre es obligatorio.")
            @Size(max = 120, message = "El nombre admite hasta 120 caracteres.") String name,
            @NotBlank(message = "El celular es obligatorio.") String phone,
            @Email(message = "Escribe un correo válido.")
            @Size(max = 254, message = "El correo admite hasta 254 caracteres.") String email,
            @NotNull(message = "Elige el rol.") UserRole role,
            /** Only used for USER; the other roles get theirs from the role. */
            Set<Permission> permissions) {

        public UserRequest {
            permissions = permissions == null ? Set.of() : Set.copyOf(permissions);
            name = name == null ? null : name.trim();
            phone = phone == null ? null : phone.trim();
            email = email == null || email.isBlank() ? null : email.trim();
        }
    }

    /** permissions is what the user may do: the granted ones for USER, everything its role allows otherwise. */
    public record UserResponse(UUID id, String name, String phone, String email, UserRole role,
            List<Permission> permissions, boolean active, boolean mustChangePassword, boolean locked,
            Instant lastLoginAt, Instant createdAt) {
        public static UserResponse of(AppUser user, Instant now) {
            return new UserResponse(user.getId(), user.getName(), PhoneNumber.format(user.getPhone()), user.getEmail(),
                    user.getRole(), user.getEffectivePermissions().stream().sorted().toList(), user.isActive(),
                    user.isMustChangePassword(), user.isLockedAt(now),
                    user.getLastLoginAt(), user.getCreatedAt());
        }
    }

    /** The temporary password is shown once to the admin, who passes it on to the user. */
    public record UserWithTemporaryPassword(UserResponse user, String temporaryPassword) { }
}
