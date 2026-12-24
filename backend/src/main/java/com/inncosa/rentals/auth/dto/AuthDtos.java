package com.inncosa.rentals.auth.dto;

import com.inncosa.rentals.auth.security.AuthenticatedUser;
import com.inncosa.rentals.shared.phone.PhoneNumber;
import com.inncosa.rentals.users.domain.Permission;
import com.inncosa.rentals.users.domain.UserRole;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() { }

    public record LoginRequest(
            @NotBlank(message = "Escribe tu número de celular.") String phone,
            @NotBlank(message = "Escribe tu contraseña.") String password) { }

    public record ChangePasswordRequest(
            @NotBlank(message = "Escribe tu contraseña actual.") String currentPassword,
            @NotBlank(message = "Escribe la nueva contraseña.") String newPassword) { }

    public record PasswordResetRequest(@NotBlank(message = "Escribe tu número de celular.") String phone) { }

    public record PasswordResetConfirmRequest(
            @NotBlank(message = "El enlace no es válido.") String token,
            @NotBlank(message = "Escribe la nueva contraseña.") String newPassword) { }

    /** permissions is what the user may do, so the app can hide everything else. */
    public record MeResponse(UUID id, String name, String phone, String email, UserRole role,
            List<Permission> permissions, boolean mustChangePassword) {
        public static MeResponse of(AuthenticatedUser user) {
            return new MeResponse(user.id(), user.name(), PhoneNumber.format(user.phone()), user.email(), user.role(),
                    user.permissions().stream().sorted().toList(), user.mustChangePassword());
        }
    }
}
