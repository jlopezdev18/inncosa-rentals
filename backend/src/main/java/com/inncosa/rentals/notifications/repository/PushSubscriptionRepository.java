package com.inncosa.rentals.notifications.repository;

import com.inncosa.rentals.notifications.domain.PushSubscription;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface PushSubscriptionRepository extends JpaRepository<PushSubscription, UUID> {
    Optional<PushSubscription> findByEndpoint(String endpoint);

    List<PushSubscription> findAllByUserIdOrderByCreatedAtDesc(UUID userId);

    List<PushSubscription> findAllByUserIdIn(Collection<UUID> userIds);

    @Transactional
    @Modifying
    @Query("delete from PushSubscription s where s.userId = :userId and s.endpoint = :endpoint")
    int deleteOwn(@Param("userId") UUID userId, @Param("endpoint") String endpoint);

    @Transactional
    @Modifying
    @Query("delete from PushSubscription s where s.id = :id")
    void deleteGone(@Param("id") UUID id);

    @Transactional
    @Modifying
    @Query("update PushSubscription s set s.lastSuccessAt = :now where s.id = :id")
    void markDelivered(@Param("id") UUID id, @Param("now") Instant now);
}
