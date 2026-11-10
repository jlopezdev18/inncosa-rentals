package com.inncosa.rentals.photos.repository;

import com.inncosa.rentals.photos.domain.*;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface PhotoRepository extends JpaRepository<Photo, UUID> {
    Optional<Photo> findByRequestId(UUID requestId);
    List<Photo> findByEquipmentIdAndPhotoTypeAndStatus(UUID equipmentId, PhotoType type, PhotoStatus status);
    List<Photo> findByRentalItemIdAndStatusOrderByConfirmedAtAscIdAsc(UUID itemId, PhotoStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Photo p where p.id = :id")
    Optional<Photo> lockById(@Param("id") UUID id);

    @Query("select new com.inncosa.rentals.photos.domain.PhotoContext(p.equipmentId, p.rentalId, p.rentalItemId, p.photoType) from Photo p where p.id = :id")
    Optional<PhotoContext> findContext(@Param("id") UUID id);

    @Query("select p.id from Photo p where p.cleanupPending = true or (p.status = 'PENDING' and p.createdAt < :cutoff)")
    List<UUID> findCleanupCandidates(@Param("cutoff") Instant cutoff);
}
