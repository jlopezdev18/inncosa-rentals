package com.inncosa.rentals.photos.service;

import com.inncosa.rentals.photos.domain.PhotoStatus;
import com.inncosa.rentals.photos.repository.PhotoRepository;
import com.inncosa.rentals.photos.storage.PhotoStorage;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class PhotoCleanupService {
    private final PhotoRepository photos;
    private final PhotoStorage storage;
    private final Clock clock;

    public PhotoCleanupService(PhotoRepository photos, PhotoStorage storage, Clock clock) {
        this.photos = photos;
        this.storage = storage;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<UUID> candidates() {
        return photos.findCleanupCandidates(clock.instant().minus(Duration.ofHours(24)));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void clean(UUID id) {
        var photo = photos.lockById(id).orElseThrow();
        if (photo.getStatus() == PhotoStatus.PENDING) {
            if (photo.getCreatedAt().plus(Duration.ofHours(24)).isAfter(clock.instant())) return;
            photo.expire();
        }
        // READY files are evidence; maintenance may remove only their temporary upload copy.
        if (photo.getStatus() != PhotoStatus.READY) storage.delete(photo.getObjectKey());
        storage.delete(photo.getStagingKey());
        photo.cleaned();
    }
}
