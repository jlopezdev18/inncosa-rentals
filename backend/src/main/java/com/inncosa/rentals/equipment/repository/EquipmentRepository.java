package com.inncosa.rentals.equipment.repository;

import com.inncosa.rentals.equipment.domain.Equipment;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EquipmentRepository extends JpaRepository<Equipment, UUID> {

    List<Equipment> findAllByOrderByCodeAsc();

    @Query(value = "SELECT nextval('equipment_code_seq')", nativeQuery = true)
    long getNextCodeSequenceValue();
}
