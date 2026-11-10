package com.inncosa.rentals.photos.storage;

import java.time.Instant;

public record SignedPhotoUrl(String url, Instant expiresAt) {
    @Override
    public String toString() { return "SignedPhotoUrl[expiresAt=" + expiresAt + "]"; }
}
