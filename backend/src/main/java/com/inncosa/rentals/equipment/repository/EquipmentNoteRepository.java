package com.inncosa.rentals.equipment.repository;
import com.inncosa.rentals.equipment.domain.EquipmentNote;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface EquipmentNoteRepository extends JpaRepository<EquipmentNote, UUID> {
    List<EquipmentNote> findAllByEquipmentIdOrderByEventDateDescCreatedAtDescIdDesc(UUID equipmentId);
    Optional<EquipmentNote> findByIdAndEquipmentId(UUID id, UUID equipmentId);
    Optional<EquipmentNote> findByEquipmentIdAndRequestId(UUID equipmentId, UUID requestId);
}
