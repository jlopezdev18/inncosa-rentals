package com.inncosa.rentals.photos.domain;

import com.inncosa.rentals.photos.dto.PhotoUploadRequest;
import com.inncosa.rentals.shared.error.ConflictException;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.Duration;
import java.util.UUID;

@Entity
@Table(name = "photos")
public class Photo {
    @Id private UUID id;
    @Column(name = "request_id", nullable = false) private UUID requestId;
    @Column(name = "equipment_id", nullable = false) private UUID equipmentId;
    @Column(name = "rental_id") private UUID rentalId;
    @Column(name = "rental_item_id") private UUID rentalItemId;
    @Enumerated(EnumType.STRING) @Column(name = "photo_type", nullable = false, length = 20) private PhotoType photoType;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private PhotoStatus status;
    @Column(name = "staging_key", nullable = false, length = 500) private String stagingKey;
    @Column(name = "object_key", nullable = false, length = 500) private String objectKey;
    @Column(name = "content_type", nullable = false, length = 30) private String contentType;
    @Column(name = "file_size", nullable = false) private long fileSize;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "created_by", nullable = false, length = 120) private String createdBy;
    @Column(name = "expires_at", nullable = false) private Instant expiresAt;
    @Column(name = "confirmed_at") private Instant confirmedAt;
    @Column(name = "cleanup_pending", nullable = false) private boolean cleanupPending;

    protected Photo() { }

    public static Photo pending(PhotoContext context, PhotoUploadRequest request, PhotoAuthor author) {
        Photo photo = new Photo();
        photo.id = UUID.randomUUID();
        photo.requestId = request.requestId();
        photo.equipmentId = context.equipmentId();
        photo.rentalId = context.rentalId();
        photo.rentalItemId = context.rentalItemId();
        photo.photoType = context.photoType();
        photo.status = PhotoStatus.PENDING;
        photo.stagingKey = "photo-uploads/" + photo.id;
        photo.objectKey = "photos/" + photo.id;
        photo.contentType = request.contentType();
        photo.fileSize = request.fileSize();
        photo.createdAt = author.now();
        photo.createdBy = author.name();
        photo.expiresAt = author.now().plus(Duration.ofMinutes(15));
        return photo;
    }

    public void requireSameRequest(PhotoContext context, PhotoUploadRequest request) {
        if (!context.equals(context()) || !contentType.equals(request.contentType()) || fileSize != request.fileSize()) {
            throw new ConflictException("El identificador de solicitud ya corresponde a otra fotografía");
        }
    }

    public void requirePending(Instant now) {
        if (status != PhotoStatus.PENDING || !expiresAt.isAfter(now)) {
            throw new ConflictException("La sesión de fotografía venció. Selecciona el archivo de nuevo.");
        }
    }

    public void confirm(Instant now) { status = PhotoStatus.READY; confirmedAt = now; cleanupPending = true; }
    public void supersede() { status = PhotoStatus.SUPERSEDED; cleanupPending = true; }
    public void expire() { status = PhotoStatus.EXPIRED; cleanupPending = true; }
    public void cleaned() { cleanupPending = false; }
    public PhotoContext context() { return new PhotoContext(equipmentId, rentalId, rentalItemId, photoType); }
    public UUID getId() { return id; }
    public UUID getRequestId() { return requestId; }
    public UUID getEquipmentId() { return equipmentId; }
    public UUID getRentalId() { return rentalId; }
    public UUID getRentalItemId() { return rentalItemId; }
    public PhotoType getPhotoType() { return photoType; }
    public PhotoStatus getStatus() { return status; }
    public String getStagingKey() { return stagingKey; }
    public String getObjectKey() { return objectKey; }
    public String getContentType() { return contentType; }
    public long getFileSize() { return fileSize; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getConfirmedAt() { return confirmedAt; }
}
