package com.inncosa.rentals.shared.error;

import java.time.Instant;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.inncosa.rentals.availability.dto.AvailabilityConflict;

public record ApiErrorResponse(
        int status,
        String error,
        String message,
        String path,
        Instant timestamp,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<AvailabilityConflict> conflicts) {
    public ApiErrorResponse(int status, String error, String message, String path, Instant timestamp) {
        this(status, error, message, path, timestamp, null);
    }
}
