package com.inncosa.rentals.photos.dto;

import com.inncosa.rentals.photos.domain.*;
import java.time.Instant;
import java.util.UUID;

public record PhotoResponse(UUID id, PhotoType photoType, UUID equipmentId, UUID rentalId,
        UUID rentalItemId, String contentType, long fileSize, Instant createdAt, String createdBy) {
    public static PhotoResponse from(Photo photo) {
        return new PhotoResponse(photo.getId(), photo.getPhotoType(), photo.getEquipmentId(),
                photo.getRentalId(), photo.getRentalItemId(), photo.getContentType(), photo.getFileSize(),
                photo.getConfirmedAt(), photo.getCreatedBy());
    }
}
