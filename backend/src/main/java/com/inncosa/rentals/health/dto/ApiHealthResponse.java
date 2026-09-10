package com.inncosa.rentals.health.dto;

import java.time.Instant;

public record ApiHealthResponse(
        String status,
        String application,
        String environment,
        Instant timestamp) {
}
