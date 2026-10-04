package com.inncosa.rentals.rentals.repository;
import com.inncosa.rentals.rentals.domain.RentalNote;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface RentalNoteRepository extends JpaRepository<RentalNote, UUID> {
    List<RentalNote> findAllByRentalIdOrderByEventDateDescCreatedAtDescIdDesc(UUID rentalId);
    Optional<RentalNote> findByIdAndRentalId(UUID id, UUID rentalId);
    Optional<RentalNote> findByRentalIdAndRequestId(UUID rentalId, UUID requestId);
}
