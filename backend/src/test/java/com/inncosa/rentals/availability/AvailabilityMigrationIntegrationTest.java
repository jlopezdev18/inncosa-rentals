package com.inncosa.rentals.availability;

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

@SpringBootTest(properties = "app.environment=migration-test")
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AvailabilityMigrationIntegrationTest extends AbstractPostgresIntegrationTest {
    @Autowired DataSource dataSource;
    @Autowired JdbcTemplate jdbc;

    @Test
    void upgradingV4PreservesExistingRentalAndEquipmentData() {
        String schema = "mvp010_upgrade";
        Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema)
                .locations("classpath:db/migration").target("4").load().migrate();
        UUID client = UUID.randomUUID();
        UUID machine = UUID.randomUUID();
        UUID rental = UUID.randomUUID();
        UUID item = UUID.randomUUID();
        jdbc.update("""
                insert into mvp010_upgrade.clients(id,name,identity_number,phone,created_at,created_by,updated_at,updated_by)
                values (?, 'Ana', '001', '9999', now(), 'system', now(), 'system')
                """, client);
        jdbc.update("""
                insert into mvp010_upgrade.equipment(id,code,name,description,status,created_at,created_by,updated_at,updated_by)
                values (?, 'EQ-0001', 'Taladro', 'Equipo', 'AVAILABLE', now(), 'system', now(), 'system')
                """, machine);
        jdbc.update("""
                insert into mvp010_upgrade.rentals(id,client_id,status,currency,created_at,created_by,updated_at,updated_by)
                values (?, ?, 'RESERVED', 'HNL', now(), 'system', now(), 'system')
                """, rental, client);
        jdbc.update("""
                insert into mvp010_upgrade.rental_items(id,rental_id,equipment_id,item_position,pricing_type,unit_price,
                    quantity,agreed_price,start_date,expected_return_date,status,created_at,created_by,updated_at,updated_by)
                values (?, ?, ?, 0, 'DAILY', 100.25, 2, 200.50, '2026-10-03', '2026-10-05', 'RESERVED', now(), 'system', now(), 'system')
                """, item, rental, machine);
        var before = jdbc.queryForMap("select * from mvp010_upgrade.rental_items where id = ?", item);
        Flyway.configure().dataSource(dataSource).schemas(schema).defaultSchema(schema)
                .locations("classpath:db/migration").load().migrate();
        var after = jdbc.queryForMap("select * from mvp010_upgrade.rental_items where id = ?", item);
        assertThat(after.remove("actual_return_date")).isNull();
        assertThat(after).isEqualTo(before);
        assertThat(jdbc.queryForObject("select count(*) from mvp010_upgrade.rentals", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select status from mvp010_upgrade.equipment where id = ?", String.class, machine)).isEqualTo("AVAILABLE");
        assertThat(jdbc.queryForObject("select count(*) from mvp010_upgrade.maintenance_periods", Integer.class)).isZero();
    }
}
