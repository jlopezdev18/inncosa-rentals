package com.inncosa.rentals.notifications.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RentalReminderRepository {
    public enum Kind { DUE_TODAY, DUE_TOMORROW, OVERDUE }

    public record Reminder(Kind kind, LocalDate returnDate, UUID rentalId, String clientName,
            String equipmentCode, String equipmentName) { }

    /*
     * Machines out on a confirmed rental with no return recorded, whose return date is today, tomorrow
     * or already passed (within the lookback). The insert claims each reminder: a row already there
     * means it went out before, so it is skipped. Confirmed rentals stay RESERVED until a delivery or
     * return flow exists, so RESERVED counts as out once its start date has come.
     */
    private static final String CLAIM = """
            with candidates as (
                select case when i.expected_return_date = :today then 'DUE_TODAY'
                            when i.expected_return_date = :tomorrow then 'DUE_TOMORROW'
                            else 'OVERDUE' end kind,
                       i.id rental_item_id, i.expected_return_date reference_date
                from rental_items i join rentals r on r.id = i.rental_id
                where i.status in ('RESERVED', 'ACTIVE', 'OVERDUE') and i.actual_return_date is null
                  and r.status in ('RESERVED', 'ACTIVE', 'OVERDUE')
                  and i.start_date <= :today
                  and i.expected_return_date between :overdueFrom and :tomorrow
            ), claimed as (
                insert into rental_reminders_sent (kind, rental_item_id, reference_date, sent_at)
                select kind, rental_item_id, reference_date, :now from candidates
                on conflict do nothing
                returning kind, rental_item_id, reference_date
            )
            select c.kind, c.reference_date, r.id rental_id, cl.name client_name, e.code equipment_code,
                   e.name equipment_name
            from claimed c join rental_items i on i.id = c.rental_item_id
            join rentals r on r.id = i.rental_id join clients cl on cl.id = r.client_id
            join equipment e on e.id = i.equipment_id
            order by c.reference_date, r.id, i.item_position
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public RentalReminderRepository(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    /** Marks the reminders due today as sent and returns them; a second call the same day returns none. */
    public List<Reminder> claim(LocalDate today, LocalDate overdueFrom, Instant now) {
        var params = new MapSqlParameterSource()
                .addValue("today", today)
                .addValue("tomorrow", today.plusDays(1))
                .addValue("overdueFrom", overdueFrom)
                .addValue("now", Timestamp.from(now));
        return jdbc.query(CLAIM, params, (rs, row) -> new Reminder(Kind.valueOf(rs.getString("kind")),
                rs.getObject("reference_date", LocalDate.class), rs.getObject("rental_id", UUID.class),
                rs.getString("client_name"), rs.getString("equipment_code"), rs.getString("equipment_name")));
    }
}
