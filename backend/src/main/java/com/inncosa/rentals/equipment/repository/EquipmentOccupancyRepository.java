package com.inncosa.rentals.equipment.repository;

import com.inncosa.rentals.equipment.domain.EquipmentOccupancy;
import com.inncosa.rentals.rentals.domain.RentalStatus;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Loads current and upcoming rentals and maintenance for many machines in one query. */
@Repository
public class EquipmentOccupancyRepository {
    private static final String SQL = """
            select i.equipment_id, 'RENTAL' source, i.status item_status, i.start_date,
                   i.expected_return_date end_date, r.id rental_id, c.name client_name
            from rental_items i join rentals r on r.id = i.rental_id join clients c on c.id = r.client_id
            where i.equipment_id in (:ids) and i.actual_return_date is null
              and i.status in ('RESERVED', 'ACTIVE', 'OVERDUE')
              and r.status not in ('DRAFT', 'CANCELLED')
              and (i.expected_return_date >= :today or i.status in ('ACTIVE', 'OVERDUE'))
            union all
            select m.equipment_id, 'MAINTENANCE', null, m.start_date, m.end_date, null, null
            from maintenance_periods m
            where m.equipment_id in (:ids) and m.cancelled_at is null and m.end_date >= :today
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public EquipmentOccupancyRepository(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    public Map<UUID, List<EquipmentOccupancy>> findCurrentAndUpcoming(Collection<UUID> equipmentIds, LocalDate today) {
        Map<UUID, List<EquipmentOccupancy>> result = new HashMap<>();
        if (equipmentIds.isEmpty()) return result;
        var params = new MapSqlParameterSource("ids", equipmentIds).addValue("today", today);
        jdbc.query(SQL, params, rs -> {
            UUID equipmentId = rs.getObject("equipment_id", UUID.class);
            LocalDate start = rs.getObject("start_date", LocalDate.class);
            LocalDate end = rs.getObject("end_date", LocalDate.class);
            EquipmentOccupancy occupancy = "MAINTENANCE".equals(rs.getString("source"))
                    ? EquipmentOccupancy.maintenance(start, end)
                    : EquipmentOccupancy.rental(RentalStatus.valueOf(rs.getString("item_status")), start, end,
                            rs.getObject("rental_id", UUID.class), rs.getString("client_name"));
            result.computeIfAbsent(equipmentId, id -> new ArrayList<>()).add(occupancy);
        });
        return result;
    }
}
