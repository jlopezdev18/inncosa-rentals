package com.inncosa.rentals.clients;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import java.util.UUID;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = "app.environment=migration-test")
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ClientPhoneMigrationIntegrationTest extends AbstractPostgresIntegrationTest {
    private static final String SCHEMA = "client_phone_upgrade";

    @Autowired DataSource dataSource;
    @Autowired JdbcTemplate jdbc;

    @Test
    void upgradeNormalizesSavedPhonesAndRejectsNewInvalidOnes() {
        migrate("12");
        UUID international = insertClient("+504 9999-0000");
        UUID dashed = insertClient("8888-1111");
        UUID digits = insertClient("33334444");
        UUID invalid = insertClient("9999");

        migrate(null);

        assertThat(phoneOf(international)).isEqualTo("99990000");
        assertThat(phoneOf(dashed)).isEqualTo("88881111");
        assertThat(phoneOf(digits)).isEqualTo("33334444");
        assertThat(phoneOf(invalid)).as("kept until someone edits the client").isEqualTo("9999");
        assertThatThrownBy(() -> insertClient("1234")).isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> insertClient("9999-0000")).isInstanceOf(DataIntegrityViolationException.class);
    }

    private void migrate(String target) {
        var configuration = Flyway.configure().dataSource(dataSource).schemas(SCHEMA).defaultSchema(SCHEMA)
                .locations("classpath:db/migration");
        if (target != null) configuration.target(target);
        configuration.load().migrate();
    }

    private UUID insertClient(String phone) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into " + SCHEMA + ".clients(id,name,identity_number,phone,created_at,created_by,updated_at,updated_by)"
                + " values (?, 'Ana', '001', ?, now(), 'system', now(), 'system')", id, phone);
        return id;
    }

    private String phoneOf(UUID id) {
        return jdbc.queryForObject("select phone from " + SCHEMA + ".clients where id = ?", String.class, id);
    }
}
