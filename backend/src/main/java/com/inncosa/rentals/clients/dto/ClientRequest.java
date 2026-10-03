package com.inncosa.rentals.clients.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClientRequest(
        @NotBlank(message = "El nombre es obligatorio.")
        @Size(max = 120, message = "El nombre admite hasta 120 caracteres.") String name,
        @NotBlank(message = "La identidad es obligatoria.")
        @Size(max = 30, message = "La identidad admite hasta 30 caracteres.") String identityNumber,
        @NotBlank(message = "El teléfono es obligatorio.")
        @Size(max = 30, message = "El teléfono admite hasta 30 caracteres.") String phone,
        @Size(max = 500, message = "La dirección admite hasta 500 caracteres.") String address,
        @Size(max = 30, message = "El RTN admite hasta 30 caracteres.") String rtn,
        @Email(message = "Escribe un correo válido.")
        @Size(max = 254, message = "El correo admite hasta 254 caracteres.") String email,
        @Size(max = 2000, message = "Las notas admiten hasta 2000 caracteres.") String notes) {

    public ClientRequest {
        name = trim(name);
        identityNumber = trim(identityNumber);
        phone = trim(phone);
        address = optional(address);
        rtn = optional(rtn);
        email = optional(email);
        notes = optional(notes);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }

    private static String optional(String value) {
        String trimmed = trim(value);
        return trimmed == null || trimmed.isBlank() ? null : trimmed;
    }
}
