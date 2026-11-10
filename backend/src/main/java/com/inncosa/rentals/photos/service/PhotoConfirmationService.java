package com.inncosa.rentals.photos.service;

import com.inncosa.rentals.audit.domain.*;
import com.inncosa.rentals.audit.service.*;
import com.inncosa.rentals.photos.domain.*;
import com.inncosa.rentals.photos.dto.PhotoResponse;
import com.inncosa.rentals.photos.repository.PhotoRepository;
import com.inncosa.rentals.photos.storage.PhotoStorage;
import com.inncosa.rentals.shared.error.ResourceNotFoundException;
import com.inncosa.rentals.shared.security.CurrentActor;
import java.time.Clock;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PhotoConfirmationService {
    private final PhotoRepository photos;
    private final PhotoContextService contexts;
    private final PhotoStorage storage;
    private final PhotoImageValidator validator;
    private final PhotoCommitCleanup cleanup;
    private final AuditService audit;
    private final Clock clock;

    public PhotoConfirmationService(PhotoRepository photos, PhotoContextService contexts, PhotoStorage storage,
            PhotoImageValidator validator, PhotoCommitCleanup cleanup, AuditService audit, Clock clock) {
        this.photos = photos;
        this.contexts = contexts;
        this.storage = storage;
        this.validator = validator;
        this.cleanup = cleanup;
        this.audit = audit;
        this.clock = clock;
    }

    @Transactional
    public PhotoResponse confirm(UUID id) {
        var context = photos.findContext(id).orElseThrow(this::missing);
        var equipment = contexts.lock(context);
        // Read the photo only after acquiring its context lock, so a waiter observes a previous confirmation.
        Photo photo = photos.lockById(id).orElseThrow(this::missing);
        if (photo.getConfirmedAt() != null) return PhotoResponse.from(photo);
        photo.requirePending(clock.instant());
        var stored = storage.read(photo.getStagingKey());
        validator.validate(photo, stored);
        var replaced = new ArrayList<UUID>();
        var previousEquipment = BusinessAuditSnapshots.equipment(equipment);
        if (photo.getPhotoType() == PhotoType.EQUIPMENT) {
            photos.findByEquipmentIdAndPhotoTypeAndStatus(photo.getEquipmentId(), PhotoType.EQUIPMENT, PhotoStatus.READY)
                    .forEach(previous -> { previous.supersede(); replaced.add(previous.getId()); });
            // Release the partial unique index before activating the replacement in the same transaction.
            photos.flush();
            equipment.changeMainPhoto(photo.getObjectKey(), clock.instant(), CurrentActor.name());
        }
        cleanup.register(photo, replaced);
        storage.promote(photo.getStagingKey(), photo.getObjectKey(), stored);
        photo.confirm(clock.instant().truncatedTo(java.time.temporal.ChronoUnit.MICROS));
        audit.record(AuditAction.CREATE, AuditEntityType.PHOTO, id, photo.getEquipmentId(), photo.getRentalId(),
                new AuditSnapshot(), snapshot(photo));
        if (photo.getPhotoType() == PhotoType.EQUIPMENT) {
            audit.record(AuditAction.UPDATE, AuditEntityType.EQUIPMENT, equipment.getId(), equipment.getId(), null,
                    previousEquipment, BusinessAuditSnapshots.equipment(equipment));
        }
        return PhotoResponse.from(photo);
    }

    private AuditSnapshot snapshot(Photo photo) {
        return new AuditSnapshot().safe("photoType", photo.getPhotoType()).safe("equipmentId", photo.getEquipmentId())
                .safe("rentalItemId", photo.getRentalItemId()).safe("fileSize", photo.getFileSize())
                .safe("contentType", photo.getContentType()).safe("status", PhotoStatus.READY);
    }

    private ResourceNotFoundException missing() { return new ResourceNotFoundException("La fotografía no existe"); }
}
