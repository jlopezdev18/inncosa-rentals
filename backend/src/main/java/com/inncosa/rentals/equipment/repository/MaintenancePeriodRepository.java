package com.inncosa.rentals.equipment.repository;

import com.inncosa.rentals.equipment.domain.MaintenancePeriod;
import java.time.LocalDate;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MaintenancePeriodRepository extends JpaRepository<MaintenancePeriod, UUID> {
    List<MaintenancePeriod> findAllByEquipmentIdOrderByStartDateAscIdAsc(UUID equipmentId);
    Optional<MaintenancePeriod> findByIdAndEquipmentId(UUID id, UUID equipmentId);

    @Query("""
            select p from MaintenancePeriod p where p.equipment.id = :equipmentId
              and p.cancelledAt is null and p.startDate <= :endDate and p.endDate >= :startDate
            order by p.startDate, p.id
            """)
    List<MaintenancePeriod> findOccupancies(@Param("equipmentId") UUID equipmentId,
            @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate);
}
