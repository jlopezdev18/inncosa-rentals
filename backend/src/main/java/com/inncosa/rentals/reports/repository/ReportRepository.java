package com.inncosa.rentals.reports.repository;

import static com.inncosa.rentals.reports.dto.ReportDtos.*;

import com.inncosa.rentals.equipment.domain.EquipmentStatus;
import com.inncosa.rentals.payments.domain.PaymentMethod;
import com.inncosa.rentals.rentals.domain.RentalStatus;
import com.inncosa.rentals.reports.dto.ReportPage;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ReportRepository {
    // Aggregate each one-to-many relation separately: joining raw items, extensions and
    // payments would multiply prices and payments for rentals with multiple machines.
    private static final String RENTAL_TOTALS = """
            with item_totals as (
                select rental_id, count(*) machine_count, sum(agreed_price) subtotal
                from rental_items group by rental_id
            ), extension_totals as (
                select i.rental_id, sum(x.additional_price) extension_total
                from rental_extensions x join rental_items i on i.id = x.rental_item_id
                group by i.rental_id
            ), payment_totals as (
                select rental_id, sum(amount) total_paid from payments
                where status = 'RECORDED' and payment_method <> 'CREDIT' group by rental_id
            ), rental_totals as (
                select r.id rental_id, r.client_id, c.name client_name, r.status, r.currency,
                       r.created_at, coalesce(i.machine_count, 0) machine_count,
                       coalesce(i.subtotal, 0) + coalesce(x.extension_total, 0) grand_total,
                       coalesce(p.total_paid, 0) total_paid,
                       coalesce(i.subtotal, 0) + coalesce(x.extension_total, 0)
                           - coalesce(p.total_paid, 0) pending_balance
                from rentals r join clients c on c.id = r.client_id
                left join item_totals i on i.rental_id = r.id
                left join extension_totals x on x.rental_id = r.id
                left join payment_totals p on p.rental_id = r.id
            )
            """;
    private static final String RECEIVED_PAYMENTS = """
            from payments p join rentals r on r.id = p.rental_id
            join clients c on c.id = r.client_id
            where p.status = 'RECORDED' and p.payment_method <> 'CREDIT'
              and p.payment_date >= :from and p.payment_date <= :to
            """;
    private final NamedParameterJdbcTemplate jdbc;

    public ReportRepository(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }

    public boolean clientExists(UUID id) {
        return Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from clients where id = :id)",
                new MapSqlParameterSource("id", id), Boolean.class));
    }

    public ReportPage<EquipmentRow, EquipmentSummary> equipment(EquipmentCategory category,
            LocalDate today, int days, int page, int size) {
        var params = pagination(page, size).addValue("today", today).addValue("until", today.plusDays(days));
        String fields;
        String source;
        String order;
        if (category == EquipmentCategory.AVAILABLE) {
            fields = """
                    e.id equipment_id, e.code equipment_code, e.name equipment_name,
                    e.status equipment_status, null rental_item_id, null rental_id,
                    null client_id, null client_name, null item_status,
                    null start_date, null expected_return_date
                    """;
            source = """
                    from equipment e where e.status in ('AVAILABLE', 'RESERVED')
                    and not exists (
                        select 1 from rental_items i where i.equipment_id = e.id
                        and i.actual_return_date is null and i.start_date <= :today
                        and (i.status = 'OVERDUE'
                            or i.status = 'ACTIVE'
                            or (i.status = 'RESERVED' and i.expected_return_date >= :today))
                    )
                    and not exists (
                        select 1 from maintenance_periods m where m.equipment_id = e.id
                        and m.cancelled_at is null and m.start_date <= :today and m.end_date >= :today
                    )
                    """;
            order = "e.code, e.id";
        } else {
            fields = """
                    e.id equipment_id, e.code equipment_code, e.name equipment_name,
                    e.status equipment_status, i.id rental_item_id, r.id rental_id,
                    c.id client_id, c.name client_name, i.status item_status,
                    i.start_date, i.expected_return_date
                    """;
            source = """
                    from rental_items i join equipment e on e.id = i.equipment_id
                    join rentals r on r.id = i.rental_id join clients c on c.id = r.client_id
                    where i.status in ('ACTIVE', 'OVERDUE') and i.actual_return_date is null
                      and i.start_date <= :today
                    """;
            source += switch (category) {
                case OVERDUE -> " and (i.status = 'OVERDUE' or i.expected_return_date < :today) ";
                case EXPIRING -> " and i.status = 'ACTIVE' and i.expected_return_date between :today and :until ";
                default -> "";
            };
            order = category == EquipmentCategory.RENTED ? "e.code, i.id" : "i.expected_return_date, i.id";
        }
        var counts = jdbc.queryForObject("select count(*) total, count(distinct e.id) machine_count " + source,
                params, (rs, row) -> new long[] {rs.getLong("total"), rs.getLong("machine_count")});
        var records = jdbc.query("select " + fields + source + " order by " + order + " limit :limit offset :offset",
                params, (rs, row) -> equipmentRow(rs));
        return new ReportPage<>(records, counts[0], page, size, new EquipmentSummary(today, counts[1]));
    }

    public ReportPage<RentalRow, RentalSummary> rentals(UUID clientId, boolean pending, int page, int size) {
        var params = pagination(page, size).addValue("clientId", clientId);
        String source = " from rental_totals where true ";
        if (clientId != null) source += " and client_id = :clientId ";
        if (pending) source += " and status in ('RESERVED', 'ACTIVE', 'OVERDUE', 'RETURNED') and pending_balance > 0 ";
        String order = pending ? "pending_balance desc, rental_id" : "created_at desc, rental_id desc";
        long count = jdbc.queryForObject(RENTAL_TOTALS + " select count(*) " + source, params, Long.class);
        var summary = jdbc.queryForObject(RENTAL_TOTALS + """
                select coalesce(sum(grand_total), 0) grand_total, coalesce(sum(total_paid), 0) total_paid,
                       coalesce(sum(pending_balance), 0) pending_balance
                """ + source, params, (rs, row) -> new RentalSummary(rs.getBigDecimal("grand_total"),
                rs.getBigDecimal("total_paid"), rs.getBigDecimal("pending_balance"), "HNL"));
        var records = jdbc.query(RENTAL_TOTALS + " select * " + source + " order by " + order
                + " limit :limit offset :offset", params, (rs, row) -> new RentalRow(
                uuid(rs, "rental_id"), uuid(rs, "client_id"), rs.getString("client_name"),
                RentalStatus.valueOf(rs.getString("status")), rs.getString("currency"), rs.getLong("machine_count"),
                rs.getTimestamp("created_at").toInstant(), rs.getBigDecimal("grand_total"),
                rs.getBigDecimal("total_paid"), rs.getBigDecimal("pending_balance")));
        return new ReportPage<>(records, count, page, size, summary);
    }

    public ReportPage<PaymentRow, PaymentSummary> payments(LocalDate from, LocalDate to,
            UUID clientId, int page, int size) {
        var params = paymentParams(from, to, clientId, page, size);
        String source = paymentSource(clientId);
        long count = jdbc.queryForObject("select count(*) " + source, params, Long.class);
        var summary = jdbc.queryForObject("select coalesce(sum(p.amount), 0) amount " + source, params,
                (rs, row) -> new PaymentSummary(rs.getBigDecimal("amount"), "HNL"));
        var records = jdbc.query("""
                select p.id payment_id, r.id rental_id, c.id client_id, c.name client_name,
                       p.payment_date, p.payment_method, p.reference, p.amount, r.currency
                """ + source + " order by p.payment_date desc, p.id desc limit :limit offset :offset", params,
                (rs, row) -> new PaymentRow(uuid(rs, "payment_id"), uuid(rs, "rental_id"), uuid(rs, "client_id"),
                        rs.getString("client_name"), rs.getObject("payment_date", LocalDate.class),
                        PaymentMethod.valueOf(rs.getString("payment_method")), rs.getString("reference"),
                        rs.getBigDecimal("amount"), rs.getString("currency")));
        return new ReportPage<>(records, count, page, size, summary);
    }

    public ReportPage<IncomeRow, IncomeSummary> income(LocalDate from, LocalDate to,
            UUID clientId, int page, int size) {
        var params = paymentParams(from, to, clientId, page, size);
        String source = paymentSource(clientId);
        long count = jdbc.queryForObject("select count(distinct p.payment_date) " + source, params, Long.class);
        var summary = jdbc.queryForObject("select coalesce(sum(p.amount), 0) amount, count(*) payment_count "
                + source, params, (rs, row) -> new IncomeSummary(rs.getBigDecimal("amount"),
                rs.getLong("payment_count"), "HNL"));
        var records = jdbc.query("select p.payment_date, count(*) payment_count, sum(p.amount) amount " + source
                + " group by p.payment_date order by p.payment_date limit :limit offset :offset", params,
                (rs, row) -> new IncomeRow(rs.getObject("payment_date", LocalDate.class),
                        rs.getLong("payment_count"), rs.getBigDecimal("amount")));
        return new ReportPage<>(records, count, page, size, summary);
    }

    private static String paymentSource(UUID clientId) {
        return RECEIVED_PAYMENTS + (clientId == null ? "" : " and r.client_id = :clientId ");
    }

    private static MapSqlParameterSource pagination(int page, int size) {
        return new MapSqlParameterSource("limit", size).addValue("offset", (long) page * size);
    }

    private static MapSqlParameterSource paymentParams(LocalDate from, LocalDate to, UUID clientId, int page, int size) {
        return pagination(page, size).addValue("from", from).addValue("to", to).addValue("clientId", clientId);
    }

    private static UUID uuid(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, UUID.class);
    }

    private static EquipmentRow equipmentRow(ResultSet rs) throws SQLException {
        String status = rs.getString("item_status");
        return new EquipmentRow(uuid(rs, "equipment_id"), rs.getString("equipment_code"),
                rs.getString("equipment_name"), EquipmentStatus.valueOf(rs.getString("equipment_status")),
                uuid(rs, "rental_item_id"), uuid(rs, "rental_id"), uuid(rs, "client_id"), rs.getString("client_name"),
                status == null ? null : RentalStatus.valueOf(status), rs.getObject("start_date", LocalDate.class),
                rs.getObject("expected_return_date", LocalDate.class));
    }
}
