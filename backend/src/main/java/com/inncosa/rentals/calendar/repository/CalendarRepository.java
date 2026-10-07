package com.inncosa.rentals.calendar.repository;

import com.inncosa.rentals.rentals.domain.RentalStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class CalendarRepository {
    public record RentalRow(UUID id, UUID rentalId, UUID equipmentId, String equipmentCode,
            String equipmentName, UUID clientId, String clientName, RentalStatus status,
            LocalDate start, LocalDate expected, LocalDate actual) { }
    public record ExtensionRow(UUID id, RentalRow item, LocalDate previous, LocalDate next, String reason) { }
    public record MaintenanceRow(UUID id, UUID equipmentId, String code, String name,
            LocalDate start, LocalDate end, String reason) { }

    private static final String FIELDS = """
            i.id, i.rental_id, i.equipment_id, e.code, e.name, r.client_id, c.name client_name,
            i.start_date, i.expected_return_date, i.actual_return_date,
            case when i.actual_return_date is not null then 'RETURNED'
                 when i.status = 'OVERDUE' or (i.status = 'ACTIVE' and i.expected_return_date < :today)
                 then 'OVERDUE' else i.status end effective_status
            """;
    private static final String SOURCE = """
            from rental_items i join rentals r on r.id = i.rental_id
            join equipment e on e.id = i.equipment_id join clients c on c.id = r.client_id
            """;
    private static final String ELIGIBLE = """
            i.status in ('RESERVED', 'ACTIVE', 'OVERDUE', 'RETURNED')
            and r.status not in ('DRAFT', 'CANCELLED')
            """;
    private final NamedParameterJdbcTemplate jdbc;
    public CalendarRepository(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    public boolean equipmentExists(UUID id) {
        return Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from equipment where id = :id)",
                new MapSqlParameterSource("id", id), Boolean.class));
    }

    public List<RentalRow> rentals(LocalDate from, LocalDate to, LocalDate today, UUID equipmentId) {
        String sql = "select " + FIELDS + SOURCE + " where " + ELIGIBLE + """
                and i.start_date <= :to and (
                    coalesce(i.actual_return_date, i.expected_return_date) >= :from
                    or (i.actual_return_date is null and (i.status = 'OVERDUE'
                        or (i.status = 'ACTIVE' and i.expected_return_date < :today))))
                """ + (equipmentId == null ? "" : " and i.equipment_id = :equipmentId");
        return jdbc.query(sql, params(from, to, today, equipmentId), (rs, n) -> item(rs));
    }

    public List<ExtensionRow> extensions(LocalDate from, LocalDate to, LocalDate today, UUID equipmentId) {
        String sql = "select " + FIELDS + """
                , x.id extension_id, x.previous_return_date, x.new_return_date, x.reason
                """ + SOURCE + " join rental_extensions x on x.rental_item_id = i.id where " + ELIGIBLE + """
                and x.previous_return_date < :to and x.new_return_date >= :from
                """ + (equipmentId == null ? "" : " and i.equipment_id = :equipmentId");
        return jdbc.query(sql, params(from, to, today, equipmentId), (rs, n) -> new ExtensionRow(
                uuid(rs, "extension_id"), item(rs), date(rs, "previous_return_date"),
                date(rs, "new_return_date"), rs.getString("reason")));
    }

    public List<MaintenanceRow> maintenance(LocalDate from, LocalDate to, UUID equipmentId) {
        String sql = """
                select m.id, m.equipment_id, e.code, e.name, m.start_date, m.end_date, m.reason
                from maintenance_periods m join equipment e on e.id = m.equipment_id
                where m.cancelled_at is null and m.start_date <= :to and m.end_date >= :from
                """ + (equipmentId == null ? "" : " and m.equipment_id = :equipmentId");
        return jdbc.query(sql, params(from, to, from, equipmentId), (rs, n) -> new MaintenanceRow(
                uuid(rs, "id"), uuid(rs, "equipment_id"), rs.getString("code"), rs.getString("name"),
                date(rs, "start_date"), date(rs, "end_date"), rs.getString("reason")));
    }

    private static MapSqlParameterSource params(LocalDate from, LocalDate to, LocalDate today, UUID equipmentId) {
        return new MapSqlParameterSource("from", from).addValue("to", to)
                .addValue("today", today).addValue("equipmentId", equipmentId);
    }
    private static RentalRow item(ResultSet rs) throws SQLException {
        return new RentalRow(uuid(rs, "id"), uuid(rs, "rental_id"), uuid(rs, "equipment_id"),
                rs.getString("code"), rs.getString("name"), uuid(rs, "client_id"), rs.getString("client_name"),
                RentalStatus.valueOf(rs.getString("effective_status")), date(rs, "start_date"),
                date(rs, "expected_return_date"), date(rs, "actual_return_date"));
    }
    private static UUID uuid(ResultSet rs, String field) throws SQLException { return rs.getObject(field, UUID.class); }
    private static LocalDate date(ResultSet rs, String field) throws SQLException { return rs.getObject(field, LocalDate.class); }
}
