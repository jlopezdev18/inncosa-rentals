package com.inncosa.rentals.calendar.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(CalendarIntegrationTest.TimeConfig.class)
class CalendarIntegrationTest extends AbstractPostgresIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired TestClock clock;
    private final ObjectMapper json = new ObjectMapper();
    private UUID client;

    @BeforeEach void seed() {
        jdbc.execute("truncate table audit_logs, clients, equipment, rentals, rental_items cascade");
        clock.time.set(Instant.parse("2026-10-04T00:30:00Z"));
        client = UUID.randomUUID();
        jdbc.update("""
                insert into clients (id, name, identity_number, phone, created_at, created_by, updated_at, updated_by)
                values (?, 'Ana', ?, '99990000', now(), 'test', now(), 'test')
                """, client, client.toString().substring(0, 8));
    }

    @Test void inclusiveRangeProjectsMultipleMachinesAndExcludesDraftsAndCancelledData() throws Exception {
        UUID rental = rental("RESERVED");
        UUID a = equipment("A");
        UUID b = equipment("B");
        UUID first = item(rental, a, "RESERVED", "2026-10-03", "2026-10-03");
        item(rental, b, "RESERVED", "2026-10-02", "2026-10-03");
        item(rental("DRAFT"), equipment("DRAFT"), "DRAFT", "2026-10-03", "2026-10-03");
        item(rental("CANCELLED"), equipment("CANCELLED"), "RESERVED", "2026-10-03", "2026-10-03");
        item(rental, equipment("CANCELLED-ITEM"), "CANCELLED", "2026-10-03", "2026-10-03");
        maintenance(a, "2026-10-03", "2026-10-03", false);
        maintenance(b, "2026-10-03", "2026-10-03", true);
        maintenance(b, "2026-10-04", "2026-10-05", false);
        var result = calendar("from=2026-10-03&to=2026-10-03");
        assertThat(result.get("today").asText()).isEqualTo("2026-10-03");
        assertThat(result.get("timeZone").asText()).isEqualTo("America/Tegucigalpa");
        assertThat(events(result)).hasSize(6);
        assertThat(events(result).stream().map(e -> e.get("equipmentCode").asText())).containsOnly("A", "B");
        var single = calendar("from=2026-10-03&to=2026-10-03&equipmentId=" + a + "&types=RENTAL,DELIVERY");
        assertThat(events(single)).hasSize(2);
        assertThat(event(single, "RENTAL:" + first).get("endDate").asText()).isEqualTo("2026-10-03");
        assertThat(calendar("from=2026-10-04&to=2026-10-04&types=RENTAL").get("events").isEmpty()).isTrue();
        assertThat(events(calendar("from=2026-10-03&to=2026-10-03&status=RESERVED"))).hasSize(5);
        assertThat(events(calendar("from=2026-10-03&to=2026-10-03&types=MAINTENANCE&status=RESERVED"))).isEmpty();
    }

    @Test void overdueOccupancyRemainsOpenInFutureWithoutMutatingPersistedState() throws Exception {
        UUID machine = equipment("LATE");
        UUID id = item(rental("ACTIVE"), machine, "ACTIVE", "2026-09-25", "2026-10-02");
        var future = calendar("from=2026-12-01&to=2026-12-07&status=OVERDUE");
        var event = event(future, "RENTAL:" + id);
        assertThat(event.get("endDate").isNull()).isTrue();
        assertThat(event.get("openEnded").asBoolean()).isTrue();
        assertThat(event.get("overdueDays").asInt()).isEqualTo(1);
        assertThat(event.get("status").asText()).isEqualTo("OVERDUE");
        assertThat(events(future)).hasSize(1);
        assertThat(jdbc.queryForObject("select status from rental_items where id = ?", String.class, id)).isEqualTo("ACTIVE");
        assertThat(jdbc.queryForObject("select count(*) from audit_logs", Integer.class)).isZero();
    }

    @Test void midnightInHondurasChangesEffectiveOverdueState() throws Exception {
        UUID id = item(rental("ACTIVE"), equipment("MIDNIGHT"), "ACTIVE", "2026-10-01", "2026-10-03");
        String filters = "from=2026-10-03&to=2026-10-05&types=RENTAL";
        assertThat(event(calendar(filters), "RENTAL:" + id).get("status").asText()).isEqualTo("ACTIVE");
        clock.time.set(Instant.parse("2026-10-04T06:00:00Z"));
        var result = calendar(filters);
        assertThat(result.get("today").asText()).isEqualTo("2026-10-04");
        assertThat(event(result, "RENTAL:" + id).get("overdueDays").asInt()).isEqualTo(1);
    }

    @Test void actualReturnClosesOccupancyAndReplacesExpectedReturnMilestone() throws Exception {
        UUID id = item(rental("ACTIVE"), equipment("BACK"), "ACTIVE", "2026-10-01", "2026-10-05");
        jdbc.update("update rental_items set actual_return_date = date '2026-10-02' where id = ?", id);
        var result = calendar("from=2026-10-01&to=2026-10-07");
        assertThat(event(result, "RENTAL:" + id).get("endDate").asText()).isEqualTo("2026-10-02");
        assertThat(event(result, "RETURN:" + id).get("startDate").asText()).isEqualTo("2026-10-02");
        assertThat(event(result, "RENTAL:" + id).get("status").asText()).isEqualTo("RETURNED");
        assertThat(events(result).stream().map(e -> e.get("type").asText())).doesNotContain("EXPECTED_RETURN");
        assertThat(events(calendar("from=2026-10-03&to=2026-10-07"))).isEmpty();
    }

    @Test void successiveExtensionsKeepStableIdsAndMoveTheDeadlineOnce() throws Exception {
        UUID id = item(rental("ACTIVE"), equipment("EXTENDED"), "ACTIVE", "2026-10-01", "2026-10-02");
        UUID first = extension(id, "2026-10-02", "2026-10-04");
        UUID second = extension(id, "2026-10-04", "2026-10-06");
        String filters = "from=2026-10-01&to=2026-10-07";
        var result = calendar(filters);
        assertThat(events(result)).hasSize(5);
        assertThat(event(result, "EXTENSION:" + first).get("startDate").asText()).isEqualTo("2026-10-03");
        assertThat(event(result, "EXTENSION:" + second).get("endDate").asText()).isEqualTo("2026-10-06");
        assertThat(event(result, "EXPECTED_RETURN:" + id).get("startDate").asText()).isEqualTo("2026-10-06");
        assertThat(event(result, "RENTAL:" + id).get("status").asText()).isEqualTo("ACTIVE");
        assertThat(calendar(filters)).isEqualTo(result);
        assertThat(events(calendar("from=2026-10-04&to=2026-10-04&types=EXTENSION"))).hasSize(1);
        assertThat(events(calendar("from=2026-10-05&to=2026-10-05&types=EXTENSION"))).hasSize(1);
    }

    @ParameterizedTest @ValueSource(strings = {
            "", "from=2026-10-01", "from=bad&to=2026-10-02", "from=2026-02-30&to=2026-03-01", "from=2026-10-03&to=2026-10-01",
            "from=2026-01-01&to=2027-01-02", "from=2026-10-01&to=2026-10-02&equipmentId=invalid",
            "from=2026-10-01&to=2026-10-02&types=UNKNOWN", "from=2026-10-01&to=2026-10-02&status=UNKNOWN",
            "from=2026-10-01&to=2026-10-02&status=DRAFT", "from=2026-10-01&to=2026-10-02&status=CANCELLED"
    }) void invalidFiltersReturn400(String filters) throws Exception {
        mvc.perform(get("/api/v1/calendar?" + filters)).andExpect(status().isBadRequest());
    }

    @Test void emptyCalendarAndMaximumInclusiveRangeAreValidButUnknownMachineIs404() throws Exception {
        assertThat(events(calendar("from=2026-01-01&to=2027-01-01"))).isEmpty();
        mvc.perform(get("/api/v1/calendar?from=2026-10-01&to=2026-10-02&equipmentId=" + UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test void publicCalendarIsReadOnly() throws Exception {
        mvc.perform(post("/api/v1/calendar")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/v1/calendar")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/v1/calendar")).andExpect(status().isUnauthorized());
    }

    @Test void extendingAnOverdueRentalThroughTheRealApiClosesItsOpenCalendarPeriod() throws Exception {
        UUID rental = rental("OVERDUE");
        UUID id = item(rental, equipment("REACTIVATED"), "OVERDUE", "2026-10-01", "2026-10-02");
        assertThat(event(calendar("from=2026-10-03&to=2026-10-07"), "RENTAL:" + id).get("openEnded").asBoolean()).isTrue();
        mvc.perform(post("/api/v1/rentals/" + rental + "/items/" + id + "/extensions")
                .contentType("application/json").content("""
                        {"requestId":"%s","newReturnDate":"2026-10-04","additionalPrice":0,"reason":"Más tiempo"}
                        """.formatted(UUID.randomUUID()))).andExpect(status().isCreated());
        var result = calendar("from=2026-10-03&to=2026-10-07");
        var current = event(result, "RENTAL:" + id);
        assertThat(current.get("status").asText()).isEqualTo("ACTIVE");
        assertThat(current.get("endDate").asText()).isEqualTo("2026-10-04");
        assertThat(current.get("openEnded").asBoolean()).isFalse();
        assertThat(current.get("overdueDays").asInt()).isZero();
        assertThat(events(result).stream().filter(e -> e.get("type").asText().equals("EXTENSION"))).hasSize(1);
        assertThat(events(calendar("from=2026-10-03&to=2026-10-07&status=OVERDUE"))).isEmpty();
        assertThat(events(calendar("from=2026-10-05&to=2026-10-07&types=RENTAL"))).isEmpty();
    }

    private JsonNode calendar(String filters) throws Exception {
        return json.readTree(mvc.perform(get("/api/v1/calendar?" + filters)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }
    private static List<JsonNode> events(JsonNode result) {
        List<JsonNode> events = new ArrayList<>(); result.get("events").forEach(events::add); return events;
    }
    private static JsonNode event(JsonNode result, String id) {
        return events(result).stream().filter(e -> e.get("id").asText().equals(id)).findFirst().orElseThrow();
    }
    private UUID equipment(String code) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into equipment (id, code, name, description, status, created_at, created_by, updated_at, updated_by)
                values (?, ?, ?, 'Calendar fixture', 'AVAILABLE', now(), 'test', now(), 'test')
                """, id, code, "Máquina " + code); return id;
    }
    private UUID rental(String status) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into rentals (id, client_id, status, currency, created_at, created_by, updated_at, updated_by)
                values (?, ?, ?, 'HNL', now(), 'test', now(), 'test')
                """, id, client, status); return id;
    }
    private UUID item(UUID rental, UUID equipment, String status, String start, String end) {
        UUID id = UUID.randomUUID();
        Integer position = jdbc.queryForObject("select count(*) from rental_items where rental_id = ?", Integer.class, rental);
        jdbc.update("""
                insert into rental_items (id, rental_id, equipment_id, item_position, pricing_type, unit_price,
                    quantity, agreed_price, start_date, expected_return_date, status, created_at, created_by, updated_at, updated_by)
                values (?, ?, ?, ?, 'FIXED', 100, 1, 100, cast(? as date), cast(? as date), ?, now(), 'test', now(), 'test')
                """, id, rental, equipment, position, start, end, status); return id;
    }
    private UUID extension(UUID item, String previous, String next) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into rental_extensions (id, rental_item_id, request_id, previous_return_date,
                    new_return_date, additional_price, reason, created_at, created_by)
                values (?, ?, ?, cast(? as date), cast(? as date), 0, 'Más tiempo', now(), 'test')
                """, id, item, UUID.randomUUID(), previous, next);
        jdbc.update("update rental_items set expected_return_date = cast(? as date) where id = ?", next, item); return id;
    }
    private void maintenance(UUID machine, String start, String end, boolean cancelled) {
        jdbc.update("""
                insert into maintenance_periods (id, equipment_id, start_date, end_date, reason,
                    created_at, created_by, updated_at, updated_by, cancelled_at)
                values (?, ?, cast(? as date), cast(? as date), 'Revisión', now(), 'test', now(), 'test',
                    case when ? then now() else null end)
                """, UUID.randomUUID(), machine, start, end, cancelled);
    }
    static class TestClock extends Clock {
        final AtomicReference<Instant> time = new AtomicReference<>();
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { return Clock.fixed(instant(), zone); }
        @Override public Instant instant() { return time.get(); }
    }
    @TestConfiguration(proxyBeanMethods = false) static class TimeConfig {
        @Bean @Primary TestClock fixedClock() { return new TestClock(); }
    }
}
