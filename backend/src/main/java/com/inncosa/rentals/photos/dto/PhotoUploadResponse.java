package com.inncosa.rentals.photos.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record PhotoUploadResponse(UUID photoId, String url, String method, Map<String, String> headers,
        Instant expiresAt, boolean confirmed) {
    // Spring can log response toString() at DEBUG; signed capabilities must stay out of those logs.
    @Override
    public String toString() {
        return "PhotoUploadResponse[photoId=" + photoId + ", expiresAt=" + expiresAt + ", confirmed=" + confirmed + "]";
    }
}
