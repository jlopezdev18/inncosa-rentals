package com.inncosa.rentals.rentals.repository;

import com.inncosa.rentals.rentals.domain.Rental;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface RentalRepository extends JpaRepository<Rental, UUID> {
    @EntityGraph(attributePaths = {"client", "items", "items.equipment"})
    List<Rental> findAllByOrderByCreatedAtDescIdDesc();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Rental r where r.id = :id")
    Optional<Rental> findForUpdate(@Param("id") UUID id);
}
