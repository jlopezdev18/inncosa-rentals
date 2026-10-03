package com.inncosa.rentals.clients.dto;

import java.time.Instant;
import java.util.UUID;

public record ClientResponse(UUID id, String name, String identityNumber, String phone, String address,
        String rtn, String email, String notes, Instant createdAt, String createdBy,
        Instant updatedAt, String updatedBy) {
}
