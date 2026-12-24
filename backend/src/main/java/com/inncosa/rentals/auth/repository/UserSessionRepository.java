package com.inncosa.rentals.auth.repository;

import com.inncosa.rentals.auth.domain.UserSession;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {
    Optional<UserSession> findByTokenHash(String tokenHash);

    @Modifying
    @Query("delete from UserSession s where s.tokenHash = :tokenHash")
    int deleteByTokenHash(String tokenHash);

    @Modifying
    @Query("delete from UserSession s where s.userId = :userId")
    int deleteAllForUser(UUID userId);

    @Modifying
    @Query("delete from UserSession s where s.userId = :userId and s.id <> :keepId")
    int deleteOthersForUser(UUID userId, UUID keepId);

    @Modifying
    @Query("delete from UserSession s where s.userId = :userId and s.expiresAt <= :now")
    int deleteExpiredForUser(UUID userId, Instant now);
}
