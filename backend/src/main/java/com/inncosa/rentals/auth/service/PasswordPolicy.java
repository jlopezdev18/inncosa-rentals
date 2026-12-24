package com.inncosa.rentals.auth.service;

import com.inncosa.rentals.shared.error.BadRequestException;
import com.inncosa.rentals.shared.phone.PhoneNumber;
import java.nio.charset.StandardCharsets;

public final class PasswordPolicy {
    public static final int MIN_LENGTH = 8;
    /** BCrypt ignores everything after 72 bytes. */
    private static final int MAX_BYTES = 72;

    private PasswordPolicy() { }

    public static void check(String password, String phone) {
        if (password == null || password.isBlank() || password.length() < MIN_LENGTH) {
            throw new BadRequestException("La contraseña debe tener al menos " + MIN_LENGTH + " caracteres.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new BadRequestException("La contraseña es demasiado larga.");
        }
        boolean onlyPhoneCharacters = password.matches("[\\d\\s+-]+");
        if (onlyPhoneCharacters && phone.equals(PhoneNumber.normalize(password))) {
            throw new BadRequestException("La contraseña no puede ser tu número de celular.");
        }
    }
}
