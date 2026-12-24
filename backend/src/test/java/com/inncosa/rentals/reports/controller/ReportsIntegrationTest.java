package com.inncosa.rentals.reports.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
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
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.security.public-reports-api=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ReportsIntegrationTest.TimeConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ReportsIntegrationTest extends AbstractPostgresIntegrationTest {
    private static final String BASE = "/api/v1/reports";
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    private final ObjectMapper json = new ObjectMapper();
    private UUID client;

    @BeforeEach
    void seed() {
        // Only the disposable PostgreSQL Testcontainers database is reset.
        jdbc.execute("truncate table audit_logs, clients, equipment, rentals, rental_items cascade");
        client = client("Ana");
    }

    @Test
    void availableMachinesUseHondurasTodayAndInclusiveOccupancyWithoutMutatingStates() throws Exception {
        equipment("01-FREE", "AVAILABLE");
        UUID future = equipment("02-FUTURE", "RESERVED");
        item(rental(client, "RESERVED"), future, "RESERVED", "2026-10-04", "2026-10-05", "100");
        UUID oldReservation = equipment("03-OLD-RESERVATION", "RESERVED");
        item(rental(client, "RESERVED"), oldReservation, "RESERVED", "2026-10-01", "2026-10-02", "100");
        UUID returned = equipment("04-RETURNED", "AVAILABLE");
        UUID returnedItem = item(rental(client, "ACTIVE"), returned, "ACTIVE", "2026-10-01", "2026-10-05", "100");
        jdbc.update("update rental_items set actual_return_date = date '2026-10-02' where id = ?", returnedItem);
        UUID cancelledMaintenance = equipment("05-CANCELLED-MAINT", "AVAILABLE");
        maintenance(cancelledMaintenance, "2026-10-03", "2026-10-03", true);
        UUID futureMaintenance = equipment("06-FUTURE-MAINT", "AVAILABLE");
        maintenance(futureMaintenance, "2026-10-04", "2026-10-05", false);
        UUID reservedToday = equipment("20-RESERVED-TODAY", "RESERVED");
        item(rental(client, "RESERVED"), reservedToday, "RESERVED", "2026-10-03", "2026-10-03", "100");
        UUID activeToday = equipment("21-ACTIVE-TODAY", "AVAILABLE");
        item(rental(client, "ACTIVE"), activeToday, "ACTIVE", "2026-10-01", "2026-10-03", "100");
        UUID activeExpired = equipment("22-ACTIVE-EXPIRED", "AVAILABLE");
        item(rental(client, "ACTIVE"), activeExpired, "ACTIVE", "2026-10-01", "2026-10-02", "100");
        UUID explicitOverdue = equipment("23-OVERDUE", "AVAILABLE");
        item(rental(client, "OVERDUE"), explicitOverdue, "OVERDUE", "2026-10-01", "2026-10-02", "100");
        UUID maintainedToday = equipment("24-MAINTAINED-TODAY", "AVAILABLE");
        maintenance(maintainedToday, "2026-10-03", "2026-10-03", false);
        equipment("25-MANUAL-RENTED", "RENTED");
        equipment("26-MANUAL-MAINT", "MAINTENANCE");
        equipment("27-INACTIVE", "INACTIVE");

        JsonNode result = report("/equipment?category=AVAILABLE&size=2");
        assertThat(result.get("summary").get("asOf").asText()).isEqualTo("2026-10-03");
        assertThat(result.get("total").asInt()).isEqualTo(6);
        assertThat(result.get("summary").get("machineCount").asInt()).isEqualTo(6);
        assertThat(strings(result, "equipmentCode")).containsExactly("01-FREE", "02-FUTURE");
        assertThat(result.get("records").get(0).get("rentalItemId").isNull()).isTrue();
        assertThat(result.get("records").get(0).get("equipmentName").asText()).isEqualTo("Machine 01-FREE");
        assertThat(strings(report("/equipment?category=AVAILABLE&page=2&size=2"), "equipmentCode"))
                .containsExactly("05-CANCELLED-MAINT", "06-FUTURE-MAINT");
        assertThat(jdbc.queryForObject("select status from rental_items where equipment_id = ?", String.class, activeExpired))
                .isEqualTo("ACTIVE");
        assertThat(jdbc.queryForObject("select count(*) from audit_logs", Integer.class)).isZero();
    }

    @Test
    void rentedAndOverdueReportsUseItemStateAndCountDistinctMachinesAcrossPages() throws Exception {
        UUID machineA = equipment("A", "RENTED");
        UUID machineB = equipment("B", "AVAILABLE");
        UUID today = item(rental(client, "ACTIVE"), machineA, "ACTIVE", "2026-10-01", "2026-10-03", "100");
        UUID yesterday = item(rental(client, "ACTIVE"), machineA, "ACTIVE", "2026-10-01", "2026-10-02", "100");
        UUID explicit = item(rental(client, "OVERDUE"), machineB, "OVERDUE", "2026-10-01", "2026-10-06", "100");
        item(rental(client, "RESERVED"), equipment("C", "RESERVED"), "RESERVED", "2026-10-01", "2026-10-03", "100");
        item(rental(client, "ACTIVE"), equipment("D", "AVAILABLE"), "ACTIVE", "2026-10-04", "2026-10-06", "100");
        UUID actualReturned = item(rental(client, "OVERDUE"), equipment("E", "AVAILABLE"), "OVERDUE", "2026-10-01", "2026-10-02", "100");
        jdbc.update("update rental_items set actual_return_date = date '2026-10-02' where id = ?", actualReturned);
        item(rental(client, "RETURNED"), equipment("F", "AVAILABLE"), "RETURNED", "2026-10-01", "2026-10-02", "100");

        JsonNode rented = report("/equipment?category=RENTED&size=1");
        assertThat(rented.get("total").asInt()).isEqualTo(3);
        assertThat(rented.get("summary").get("machineCount").asInt()).isEqualTo(2);
        List<String> firstTwo = List.of(today.toString(), yesterday.toString()).stream().sorted().toList();
        assertThat(strings(rented, "rentalItemId")).containsExactly(firstTwo.get(0));
        assertThat(strings(report("/equipment?category=RENTED&page=1&size=1"), "rentalItemId"))
                .containsExactly(firstTwo.get(1));
        JsonNode overdue = report("/equipment?category=OVERDUE");
        assertThat(strings(overdue, "rentalItemId")).containsExactly(yesterday.toString(), explicit.toString());
        assertThat(overdue.get("summary").get("machineCount").asInt()).isEqualTo(2);
        JsonNode first = overdue.get("records").get(0);
        assertThat(first.get("clientId").asText()).isEqualTo(client.toString());
        assertThat(first.get("clientName").asText()).isEqualTo("Ana");
        assertThat(first.get("rentalId").asText()).isNotBlank();
        assertThat(first.get("startDate").asText()).isEqualTo("2026-10-01");
    }

    @Test
    void expiringWindowIncludesTodayAndThirdDayAndExcludesReservationsOverdueAndReturned() throws Exception {
        UUID today = item(rental(client, "ACTIVE"), equipment("A", "RENTED"), "ACTIVE", "2026-10-01", "2026-10-03", "100");
        UUID thirdDay = item(rental(client, "ACTIVE"), equipment("B", "RENTED"), "ACTIVE", "2026-10-01", "2026-10-06", "100");
        UUID fourthDay = item(rental(client, "ACTIVE"), equipment("C", "RENTED"), "ACTIVE", "2026-10-01", "2026-10-07", "100");
        item(rental(client, "ACTIVE"), equipment("D", "RENTED"), "ACTIVE", "2026-10-01", "2026-10-02", "100");
        item(rental(client, "OVERDUE"), equipment("E", "RENTED"), "OVERDUE", "2026-10-01", "2026-10-04", "100");
        item(rental(client, "RESERVED"), equipment("F", "RESERVED"), "RESERVED", "2026-10-01", "2026-10-04", "100");
        item(rental(client, "ACTIVE"), equipment("G", "AVAILABLE"), "ACTIVE", "2026-10-04", "2026-10-06", "100");
        UUID returned = item(rental(client, "ACTIVE"), equipment("H", "AVAILABLE"), "ACTIVE", "2026-10-01", "2026-10-03", "100");
        jdbc.update("update rental_items set actual_return_date = date '2026-10-03' where id = ?", returned);

        assertThat(strings(report("/equipment?category=EXPIRING"), "rentalItemId"))
                .containsExactly(today.toString(), thirdDay.toString());
        assertThat(strings(report("/equipment?category=EXPIRING&days=0"), "rentalItemId"))
                .containsExactly(today.toString());
        assertThat(strings(report("/equipment?category=EXPIRING&days=365"), "rentalItemId"))
                .containsExactly(today.toString(), thirdDay.toString(), fourthDay.toString());
    }

    @Test
    void extensionsMoveTheEffectiveDeadlineAndAreIncludedOnceInTheCurrentBalance() throws Exception {
        UUID rental = rental(client, "ACTIVE");
        UUID item = item(rental, equipment("A", "RENTED"), "ACTIVE", "2026-10-01", "2026-10-02", "100");
        extension(item, "2026-10-02", "2026-10-05", "25.50");
        extension(item, "2026-10-05", "2026-10-06", "0");
        payment(rental, "2026-10-01", "100", "CASH", "RECORDED");

        assertThat(report("/equipment?category=OVERDUE").get("total").asInt()).isZero();
        JsonNode expiring = report("/equipment?category=EXPIRING");
        assertThat(strings(expiring, "rentalItemId")).containsExactly(item.toString());
        assertThat(expiring.get("records").get(0).get("expectedReturnDate").asText()).isEqualTo("2026-10-06");
        JsonNode balances = report("/pending-balances");
        money(balances.get("records").get(0), "grandTotal", "125.50");
        money(balances.get("records").get(0), "pendingBalance", "25.50");
    }

    @Test
    void clientRentalsIncludeAllStatesAndIndependentMoneyAggregatesDespiteMultipleChildren() throws Exception {
        UUID active = rental(client, "ACTIVE");
        UUID first = item(active, equipment("A", "RENTED"), "ACTIVE", "2026-10-01", "2026-10-03", "100");
        UUID second = item(active, equipment("B", "RENTED"), "ACTIVE", "2026-10-01", "2026-10-03", "200");
        extension(first, "2026-10-03", "2026-10-04", "25.50");
        extension(first, "2026-10-04", "2026-10-05", "10");
        extension(second, "2026-10-03", "2026-10-04", "14.50");
        payment(active, "2026-10-01", "100", "CASH", "RECORDED");
        payment(active, "2026-10-02", "50.25", "TRANSFER", "RECORDED");
        payment(active, "2026-10-03", "30", "CREDIT", "RECORDED");
        payment(active, "2026-10-03", "99", "CARD", "VOIDED");
        List<UUID> ids = new ArrayList<>();
        ids.add(active);
        for (String state : List.of("DRAFT", "RESERVED", "OVERDUE", "RETURNED", "CANCELLED")) {
            UUID id = rental(client, state);
            item(id, equipment(state, "AVAILABLE"), state, "2026-10-01", "2026-10-03", "10");
            ids.add(id);
        }
        UUID other = rental(client("Luis"), "ACTIVE");
        item(other, equipment("OTHER", "RENTED"), "ACTIVE", "2026-10-01", "2026-10-03", "999");

        JsonNode page = report("/rentals-by-client?clientId=" + client + "&size=1");
        assertThat(page.get("total").asInt()).isEqualTo(6);
        money(page.get("summary"), "grandTotal", "400");
        money(page.get("summary"), "totalPaid", "150.25");
        money(page.get("summary"), "pendingBalance", "249.75");
        assertThat(page.get("summary").get("currency").asText()).isEqualTo("HNL");
        JsonNode all = report("/rentals-by-client?clientId=" + client);
        assertThat(strings(all, "rentalId")).containsExactlyElementsOf(ids.stream().map(UUID::toString).sorted(java.util.Comparator.reverseOrder()).toList());
        assertThat(strings(all, "status")).containsExactlyInAnyOrder("DRAFT", "RESERVED", "ACTIVE", "OVERDUE", "RETURNED", "CANCELLED");
        JsonNode activeRecord = record(all, "rentalId", active);
        assertThat(activeRecord.get("machineCount").asInt()).isEqualTo(2);
        money(activeRecord, "grandTotal", "350");
        money(activeRecord, "totalPaid", "150.25");
        money(activeRecord, "pendingBalance", "199.75");
        assertThat(activeRecord.get("createdAt").asText()).isNotBlank();
    }

    @Test
    void pendingBalancesExcludeDraftCancelledAndSettledButIncludeReturnedAndSortByDebt() throws Exception {
        List<UUID> debts = new ArrayList<>();
        for (String state : List.of("RESERVED", "ACTIVE", "OVERDUE", "RETURNED")) {
            UUID id = rental(client, state);
            item(id, equipment(state, "AVAILABLE"), state, "2026-10-01", "2026-10-03", "100");
            payment(id, "2026-10-01", "20", "CASH", "RECORDED");
            payment(id, "2026-10-01", "10", "CREDIT", "RECORDED");
            debts.add(id);
        }
        for (String state : List.of("DRAFT", "CANCELLED")) {
            UUID id = rental(client, state);
            item(id, equipment(state, "AVAILABLE"), state, "2026-10-01", "2026-10-03", "500");
        }
        UUID settled = rental(client, "RETURNED");
        item(settled, equipment("SETTLED", "AVAILABLE"), "RETURNED", "2026-10-01", "2026-10-03", "100");
        payment(settled, "2026-10-01", "100", "CARD", "RECORDED");
        UUID larger = rental(client("Luis"), "ACTIVE");
        item(larger, equipment("LARGE", "RENTED"), "ACTIVE", "2026-10-01", "2026-10-03", "300");

        JsonNode filtered = report("/pending-balances?clientId=" + client + "&size=1");
        assertThat(filtered.get("total").asInt()).isEqualTo(4);
        money(filtered.get("summary"), "grandTotal", "400");
        money(filtered.get("summary"), "totalPaid", "80");
        money(filtered.get("summary"), "pendingBalance", "320");
        assertThat(strings(report("/pending-balances?clientId=" + client), "rentalId"))
                .containsExactlyElementsOf(debts.stream().map(UUID::toString).sorted().toList());
        JsonNode all = report("/pending-balances?size=1");
        assertThat(strings(all, "rentalId")).containsExactly(larger.toString());
        assertThat(all.get("total").asInt()).isEqualTo(5);
        money(all.get("summary"), "pendingBalance", "620");
    }

    @Test
    void paymentsAndIncomeShareInclusiveMoneyRulesIncludingDraftAndCancelledRentalReceipts() throws Exception {
        UUID draft = rental(client, "DRAFT");
        UUID cancelled = rental(client, "CANCELLED");
        UUID draftReceipt = payment(draft, "2026-10-01", "10.25", "CASH", "RECORDED");
        UUID cancelledReceipt = payment(cancelled, "2026-10-03", "20.75", "TRANSFER", "RECORDED");
        UUID third = payment(draft, "2026-10-03", "5", "CARD", "RECORDED");
        payment(draft, "2026-09-30", "1", "CASH", "RECORDED");
        payment(draft, "2026-10-04", "2", "CASH", "RECORDED");
        payment(draft, "2026-10-02", "500", "CREDIT", "RECORDED");
        payment(draft, "2026-10-02", "600", "CASH", "VOIDED");
        UUID otherClient = client("Luis");
        payment(rental(otherClient, "ACTIVE"), "2026-10-02", "100", "OTHER", "RECORDED");
        String filters = "?from=2026-10-01&to=2026-10-03&clientId=" + client;

        JsonNode page = report("/received-payments" + filters + "&size=1");
        assertThat(page.get("total").asInt()).isEqualTo(3);
        money(page.get("summary"), "receivedTotal", "36");
        JsonNode received = report("/received-payments" + filters);
        List<String> sameDay = List.of(cancelledReceipt.toString(), third.toString()).stream().sorted(java.util.Comparator.reverseOrder()).toList();
        assertThat(strings(received, "paymentId")).containsExactly(sameDay.get(0), sameDay.get(1), draftReceipt.toString());
        JsonNode receipt = record(received, "paymentId", cancelledReceipt);
        assertThat(receipt.get("clientName").asText()).isEqualTo("Ana");
        assertThat(receipt.get("rentalId").asText()).isEqualTo(cancelled.toString());
        assertThat(receipt.get("paymentMethod").asText()).isEqualTo("TRANSFER");
        assertThat(receipt.get("reference").asText()).isEqualTo("Fixture receipt");
        assertThat(receipt.get("currency").asText()).isEqualTo("HNL");
        JsonNode income = report("/income" + filters + "&size=1");
        assertThat(income.get("total").asInt()).isEqualTo(2);
        assertThat(income.get("summary").get("paymentCount").asInt()).isEqualTo(3);
        money(income.get("summary"), "receivedTotal", "36");
        assertThat(strings(income, "date")).containsExactly("2026-10-01");
        money(income.get("records").get(0), "amount", "10.25");
        JsonNode secondDay = report("/income" + filters + "&page=1&size=1").get("records").get(0);
        assertThat(secondDay.get("date").asText()).isEqualTo("2026-10-03");
        assertThat(secondDay.get("paymentCount").asInt()).isEqualTo(2);
        money(secondDay, "amount", "25.75");
        JsonNode oneDay = report("/received-payments?from=2026-10-03&to=2026-10-03&clientId=" + client);
        assertThat(oneDay.get("total").asInt()).isEqualTo(2);
        money(oneDay.get("summary"), "receivedTotal", "25.75");
        money(report("/income?from=2026-10-01&to=2026-10-03").get("summary"), "receivedTotal", "136");
        assertThat(jdbc.queryForObject("select count(*) from audit_logs", Integer.class)).isZero();
    }

    @Test
    void emptyReportsAndPagesReturnStableEnvelopesAndZeroFullResultSummaries() throws Exception {
        for (String category : List.of("AVAILABLE", "RENTED", "OVERDUE", "EXPIRING")) {
            JsonNode result = report("/equipment?category=" + category);
            empty(result);
            assertThat(result.get("summary").get("machineCount").asInt()).isZero();
        }
        for (String endpoint : List.of("/rentals-by-client?clientId=" + client, "/pending-balances?clientId=" + client)) {
            JsonNode result = report(endpoint);
            empty(result);
            money(result.get("summary"), "grandTotal", "0");
            money(result.get("summary"), "totalPaid", "0");
            money(result.get("summary"), "pendingBalance", "0");
        }
        for (String endpoint : List.of("/received-payments", "/income")) {
            JsonNode result = report(endpoint + "?from=2026-10-03&to=2026-10-03");
            empty(result);
            money(result.get("summary"), "receivedTotal", "0");
            assertThat(result.get("summary").get("currency").asText()).isEqualTo("HNL");
        }
        equipment("A", "AVAILABLE");
        JsonNode beyondLastPage = report("/equipment?category=AVAILABLE&page=5&size=1");
        assertThat(beyondLastPage.get("records").isEmpty()).isTrue();
        assertThat(beyondLastPage.get("total").asInt()).isEqualTo(1);
        assertThat(beyondLastPage.get("summary").get("machineCount").asInt()).isEqualTo(1);
        assertThat(beyondLastPage.get("page").asInt()).isEqualTo(5);
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/equipment", "/equipment?category=BOGUS", "/equipment?category=AVAILABLE&page=-1",
        "/equipment?category=AVAILABLE&size=0", "/equipment?category=AVAILABLE&size=101",
        "/equipment?category=AVAILABLE&page=no", "/equipment?category=EXPIRING&days=-1",
        "/equipment?category=EXPIRING&days=366", "/equipment?category=EXPIRING&days=no",
        "/rentals-by-client", "/rentals-by-client?clientId=bad", "/pending-balances?clientId=bad",
        "/received-payments", "/received-payments?from=2026-10-01", "/income?to=2026-10-03",
        "/received-payments?from=2026-02-30&to=2026-10-03",
        "/income?from=2026-10-04&to=2026-10-03",
        "/received-payments?from=2026-10-01&to=2026-10-03&clientId=bad",
        "/income?from=2026-10-01&to=2026-10-03&page=-1",
        "/pending-balances?size=101"
    })
    void invalidFiltersAreBadRequests(String endpoint) throws Exception {
        mvc.perform(get(BASE + endpoint)).andExpect(status().isBadRequest());
    }

    @Test
    void nonexistentClientsReturnNotFoundOnEveryClientFilteredReport() throws Exception {
        UUID missing = UUID.randomUUID();
        for (String endpoint : List.of("/rentals-by-client?clientId=" + missing,
                "/pending-balances?clientId=" + missing,
                "/received-payments?from=2026-10-01&to=2026-10-03&clientId=" + missing,
                "/income?from=2026-10-01&to=2026-10-03&clientId=" + missing)) {
            mvc.perform(get(BASE + endpoint)).andExpect(status().isNotFound());
        }
    }

    @Test
    void enabledPublicReportsPermitOnlyReads() throws Exception {
        mvc.perform(post(BASE + "/equipment")).andExpect(status().isUnauthorized());
        mvc.perform(put(BASE + "/income")).andExpect(status().isUnauthorized());
        mvc.perform(delete(BASE + "/pending-balances")).andExpect(status().isUnauthorized());
    }

    private JsonNode report(String endpoint) throws Exception {
        return json.readTree(mvc.perform(get(BASE + endpoint)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }

    private static List<String> strings(JsonNode report, String field) {
        List<String> values = new ArrayList<>();
        report.get("records").forEach(record -> values.add(record.get(field).asText()));
        return values;
    }

    private static JsonNode record(JsonNode report, String field, UUID id) {
        for (JsonNode record : report.get("records")) {
            if (record.get(field).asText().equals(id.toString())) return record;
        }
        throw new AssertionError("Missing report record " + id);
    }

    private static void money(JsonNode node, String field, String expected) {
        assertThat(node.hasNonNull(field)).as("monetary field %s", field).isTrue();
        assertThat(new BigDecimal(node.get(field).asText())).isEqualByComparingTo(expected);
    }

    private static void empty(JsonNode report) {
        assertThat(report.get("records").isEmpty()).isTrue();
        assertThat(report.get("total").asInt()).isZero();
        assertThat(report.get("page").asInt()).isZero();
        assertThat(report.get("size").asInt()).isEqualTo(20);
    }

    private UUID client(String name) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into clients (id, name, identity_number, phone, created_at, created_by, updated_at, updated_by)
                values (?, ?, ?, '99990000', now(), 'test', now(), 'test')
                """, id, name, id.toString().substring(0, 8));
        return id;
    }

    private UUID equipment(String code, String status) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into equipment (id, code, name, description, status, created_at, created_by, updated_at, updated_by)
                values (?, ?, ?, 'Report fixture', ?, now(), 'test', now(), 'test')
                """, id, code, "Machine " + code, status);
        return id;
    }

    private UUID rental(UUID owner, String status) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into rentals (id, client_id, status, currency, created_at, created_by, updated_at, updated_by)
                values (?, ?, ?, 'HNL', timestamptz '2026-10-01 12:00:00Z', 'test', now(), 'test')
                """, id, owner, status);
        return id;
    }

    private UUID item(UUID rental, UUID machine, String status, String start, String end, String price) {
        UUID id = UUID.randomUUID();
        Integer position = jdbc.queryForObject("select count(*) from rental_items where rental_id = ?", Integer.class, rental);
        jdbc.update("""
                insert into rental_items (id, rental_id, equipment_id, item_position, pricing_type, unit_price,
                    quantity, agreed_price, start_date, expected_return_date, status, created_at, created_by, updated_at, updated_by)
                values (?, ?, ?, ?, 'FIXED', ?, 1, ?, cast(? as date), cast(? as date), ?, now(), 'test', now(), 'test')
                """, id, rental, machine, position, new BigDecimal(price), new BigDecimal(price), start, end, status);
        return id;
    }

    private void extension(UUID item, String previous, String next, String price) {
        jdbc.update("""
                insert into rental_extensions (id, rental_item_id, request_id, previous_return_date,
                    new_return_date, additional_price, reason, created_at, created_by)
                values (?, ?, ?, cast(? as date), cast(? as date), ?, 'Report fixture', now(), 'test')
                """, UUID.randomUUID(), item, UUID.randomUUID(), previous, next, new BigDecimal(price));
        jdbc.update("update rental_items set expected_return_date = cast(? as date) where id = ?", next, item);
    }

    private UUID payment(UUID rental, String date, String amount, String method, String status) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                insert into payments (id, rental_id, request_id, amount, payment_method, reference, payment_date,
                    status, created_at, created_by, voided_at, voided_by, void_reason)
                values (?, ?, ?, ?, ?, 'Fixture receipt', cast(? as date), ?, now(), 'test',
                    case when ? = 'VOIDED' then now() else null end,
                    case when ? = 'VOIDED' then 'test' else null end,
                    case when ? = 'VOIDED' then 'Fixture void' else null end)
                """, id, rental, UUID.randomUUID(), new BigDecimal(amount), method, date, status, status, status, status);
        return id;
    }

    private void maintenance(UUID machine, String start, String end, boolean cancelled) {
        jdbc.update("""
                insert into maintenance_periods (id, equipment_id, start_date, end_date, reason,
                    created_at, created_by, updated_at, updated_by, cancelled_at)
                values (?, ?, cast(? as date), cast(? as date), 'Report fixture', now(), 'test', now(), 'test',
                    case when ? then now() else null end)
                """, UUID.randomUUID(), machine, start, end, cancelled);
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TimeConfig {
        @Bean @Primary Clock fixedClock() {
            // October 4 UTC is still October 3 in America/Tegucigalpa.
            return Clock.fixed(Instant.parse("2026-10-04T00:30:00Z"), ZoneOffset.UTC);
        }
    }
}
