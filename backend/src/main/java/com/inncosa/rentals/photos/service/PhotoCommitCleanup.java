package com.inncosa.rentals.photos.service;

import com.inncosa.rentals.photos.domain.Photo;
import com.inncosa.rentals.photos.storage.PhotoStorage;
import java.util.*;
import org.slf4j.*;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.*;

@Component
public class PhotoCommitCleanup {
    private static final Logger LOG = LoggerFactory.getLogger(PhotoCommitCleanup.class);
    private final PhotoCleanupService cleanup;
    private final PhotoStorage storage;

    public PhotoCommitCleanup(PhotoCleanupService cleanup, PhotoStorage storage) {
        this.cleanup = cleanup;
        this.storage = storage;
    }

    public void register(Photo photo, List<UUID> replacedIds) {
        var ids = new ArrayList<>(replacedIds);
        ids.add(photo.getId());
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_COMMITTED) ids.forEach(PhotoCommitCleanup.this::tryCleanup);
                else compensate(photo);
            }
        });
    }

    private void tryCleanup(UUID id) {
        try { cleanup.clean(id); }
        catch (RuntimeException exception) {
            // Keep the persisted marker so the maintenance command can retry without undoing the new photo.
            LOG.warn("Photo cleanup remains pending for {}", id);
        }
    }

    private void compensate(Photo photo) {
        try { storage.delete(photo.getObjectKey()); }
        catch (RuntimeException exception) {
            LOG.warn("Photo rollback cleanup remains pending for {}", photo.getId());
        }
    }
}
