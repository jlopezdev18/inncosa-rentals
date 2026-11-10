package com.inncosa.rentals.photos.service;

import com.inncosa.rentals.photos.domain.*;
import com.inncosa.rentals.photos.dto.*;
import com.inncosa.rentals.photos.repository.PhotoRepository;
import com.inncosa.rentals.photos.storage.PhotoStorage;
import com.inncosa.rentals.shared.error.*;
import com.inncosa.rentals.shared.security.CurrentActor;
import java.time.Clock;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PhotoSessionService {
    private final PhotoRepository photos;
    private final PhotoContextService contexts;
    private final PhotoImageValidator validator;
    private final PhotoStorage storage;
    private final Clock clock;

    public PhotoSessionService(PhotoRepository photos, PhotoContextService contexts, PhotoImageValidator validator,
            PhotoStorage storage, Clock clock) {
        this.photos = photos;
        this.contexts = contexts;
        this.validator = validator;
        this.storage = storage;
        this.clock = clock;
    }

    public PhotoUploadResponse equipment(UUID equipmentId, PhotoUploadRequest request) {
        if (request.photoType() != null && request.photoType() != PhotoType.EQUIPMENT) {
            throw new BadRequestException("La fotografía principal debe ser de tipo EQUIPMENT");
        }
        return prepare(contexts.equipment(equipmentId), request);
    }

    public PhotoUploadResponse rental(UUID rentalId, UUID itemId, PhotoUploadRequest request) {
        var context = contexts.rental(rentalId, itemId, request.photoType());
        contexts.lock(context);
        return prepare(context, request);
    }

    private PhotoUploadResponse prepare(PhotoContext context, PhotoUploadRequest request) {
        validator.validateDeclaration(request.contentType(), request.fileSize());
        Photo photo = photos.findByRequestId(request.requestId()).orElseGet(() -> photos.save(
                Photo.pending(context, request, new PhotoAuthor(CurrentActor.name(), clock.instant()))));
        photo.requireSameRequest(context, request);
        if (photo.getConfirmedAt() != null) {
            return new PhotoUploadResponse(photo.getId(), null, "PUT", Map.of(), photo.getExpiresAt(), true);
        }
        photo.requirePending(clock.instant());
        var signed = storage.signUpload(photo.getStagingKey(), photo.getContentType());
        return new PhotoUploadResponse(photo.getId(), signed.url(), "PUT",
                Map.of("Content-Type", photo.getContentType()), signed.expiresAt(), false);
    }
}
