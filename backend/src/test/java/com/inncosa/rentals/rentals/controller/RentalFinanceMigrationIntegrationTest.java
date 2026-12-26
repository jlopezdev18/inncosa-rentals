package com.inncosa.rentals.rentals.controller;

import static org.assertj.core.api.Assertions.*;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "app.environment=finance-migration-test")
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RentalFinanceMigrationIntegrationTest extends AbstractPostgresIntegrationTest {
    @Autowired DataSource dataSource;
    @Autowired JdbcTemplate jdbc;

    @Test
    void upgradingV5PreservesAgreementsAndMaintenanceAndCreatesEmptyFinancialHistories() {
        String schema = "mvp011_012_upgrade";
        Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema)
                .locations("classpath:db/migration").target("5").load().migrate();
        UUID client = UUID.randomUUID();
        UUID machine = UUID.randomUUID();
        UUID rental = UUID.randomUUID();
        UUID item = UUID.randomUUID();
        jdbc.update("""
                insert into mvp011_012_upgrade.clients(id,name,identity_number,phone,created_at,created_by,updated_at,updated_by)
                values (?, 'Ana', '001', '9999', now(), 'system', now(), 'system')
                """, client);
        jdbc.update("""
                insert into mvp011_012_upgrade.equipment(id,code,name,description,status,created_at,created_by,updated_at,updated_by)
                values (?, 'EQ-0001', 'Taladro', 'Equipo', 'AVAILABLE', now(), 'system', now(), 'system')
                """, machine);
        jdbc.update("""
                insert into mvp011_012_upgrade.rentals(id,client_id,status,currency,created_at,created_by,updated_at,updated_by)
                values (?, ?, 'ACTIVE', 'HNL', now(), 'system', now(), 'system')
                """, rental, client);
        jdbc.update("""
                insert into mvp011_012_upgrade.rental_items(id,rental_id,equipment_id,item_position,pricing_type,unit_price,
                    quantity,agreed_price,start_date,expected_return_date,status,created_at,created_by,updated_at,updated_by)
                values (?, ?, ?, 0, 'DAILY', 100.25, 2, 200.50, '2026-10-03', '2026-10-05', 'ACTIVE', now(), 'system', now(), 'system')
                """, item, rental, machine);
        jdbc.update("""
                insert into mvp011_012_upgrade.maintenance_periods(id,equipment_id,start_date,end_date,reason,created_at,created_by,updated_at,updated_by)
                values (?, ?, '2026-12-01', '2026-12-03', 'Revisión', now(), 'system', now(), 'system')
                """, UUID.randomUUID(), machine);
        var rentalBefore = jdbc.queryForMap("select * from mvp011_012_upgrade.rentals where id = ?", rental);
        var itemBefore = jdbc.queryForMap("select * from mvp011_012_upgrade.rental_items where id = ?", item);
        var maintenanceBefore = jdbc.queryForMap("select * from mvp011_012_upgrade.maintenance_periods");
        Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema)
                .locations("classpath:db/migration").load().migrate();
        // Later migrations may add columns (V16: cancellation details); existing values must not change.
        var rentalAfter = jdbc.queryForMap("select * from mvp011_012_upgrade.rentals where id = ?", rental);
        assertThat(rentalAfter).containsAllEntriesOf(rentalBefore);
        assertThat(rentalAfter).containsEntry("cancelled_at", null).containsEntry("cancelled_by", null)
                .containsEntry("cancellation_reason", null);
        assertThat(jdbc.queryForMap("select * from mvp011_012_upgrade.rental_items where id = ?", item)).isEqualTo(itemBefore);
        assertThat(jdbc.queryForMap("select * from mvp011_012_upgrade.maintenance_periods")).isEqualTo(maintenanceBefore);
        for (String table : new String[]{"payments", "rental_extensions", "payment_void_audits"}) {
            assertThat(jdbc.queryForObject("select count(*) from mvp011_012_upgrade." + table, Integer.class)).isZero();
        }
    }
}
