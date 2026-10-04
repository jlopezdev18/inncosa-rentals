package com.inncosa.rentals.rentals.repository;

import com.inncosa.rentals.rentals.domain.RentalItem;
import com.inncosa.rentals.rentals.domain.RentalStatus;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RentalItemRepository extends JpaRepository<RentalItem, UUID> {
    @Query("""
            select i from RentalItem i
            where i.equipment.id = :equipmentId and i.status in :statuses
              and i.actualReturnDate is null and i.startDate <= :endDate
              and (i.expectedReturnDate >= :startDate or i.status = :overdue
                   or (i.status = :active and i.expectedReturnDate < :today))
            order by i.startDate, i.id
            """)
    List<RentalItem> findOccupancies(@Param("equipmentId") UUID equipmentId,
            @Param("startDate") LocalDate startDate, @Param("endDate") LocalDate endDate,
            @Param("today") LocalDate today, @Param("statuses") List<RentalStatus> statuses,
            @Param("active") RentalStatus active, @Param("overdue") RentalStatus overdue);
}
