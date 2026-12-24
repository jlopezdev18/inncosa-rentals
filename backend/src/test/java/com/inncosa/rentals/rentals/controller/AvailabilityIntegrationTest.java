package com.inncosa.rentals.rentals.controller;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import com.inncosa.rentals.availability.domain.AvailabilityConflictException;
import com.inncosa.rentals.availability.dto.AvailabilityWindow;
import com.inncosa.rentals.availability.service.AvailabilityService;
import com.inncosa.rentals.equipment.dto.*;
import com.inncosa.rentals.equipment.service.*;
import com.inncosa.rentals.rentals.repository.RentalRepository;
import com.inncosa.rentals.rentals.service.RentalService;
import com.inncosa.rentals.shared.error.ConflictException;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.*;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest(properties = "app.security.public-rentals-api=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Import(AvailabilityIntegrationTest.TimeConfig.class)
class AvailabilityIntegrationTest extends AbstractPostgresIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired RentalService rentals;
    @Autowired RentalRepository rentalRepository;
    @Autowired MaintenancePeriodService maintenance;
    @Autowired EquipmentService equipment;
    @Autowired AvailabilityService availability;
    @Autowired PlatformTransactionManager transactionManager;
    private final ObjectMapper json = new ObjectMapper();
    private UUID client;
    private UUID first;
    private UUID second;

    @BeforeEach
    void seed() throws Exception {
        jdbc.update("delete from maintenance_periods");
        jdbc.update("delete from rental_items");
        jdbc.update("delete from rentals");
        jdbc.update("delete from equipment");
        jdbc.update("delete from clients");
        client = UUID.fromString(create("/api/v1/clients", Map.of("name", "Ana", "identityNumber", "001", "phone", "9999-0000")).get("id").asText());
        first = machine("Taladro");
        second = machine("Mezcladora");
    }

    @Test
    void overlappingDraftsAreAllowedButOnlyOneCanBeConfirmed() throws Exception {
        UUID booked = draft(first, "2026-10-03", "2026-10-05");
        UUID rejected = draft(first, "2026-10-05", "2026-10-07");
        JsonNode before = read(rejected);
        mvc.perform(post("/api/v1/rentals/{id}/confirm", booked)).andExpect(status().isOk());
        JsonNode reserved = read(booked);
        String code = reserved.get("items").get(0).get("equipmentCode").asText();
        mvc.perform(post("/api/v1/rentals/{id}/confirm", rejected)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409)).andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.path").value("/api/v1/rentals/" + rejected + "/confirm"))
                .andExpect(jsonPath("$.timestamp").exists())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString(code)))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("2026-10-05")))
                .andExpect(jsonPath("$.conflicts[0].equipmentId").value(first.toString()))
                .andExpect(jsonPath("$.conflicts[0].source").value("RENTAL"))
                .andExpect(jsonPath("$.conflicts[0].referenceId").value(booked.toString()))
                .andExpect(jsonPath("$.conflicts[0].rentalItemId").value(reserved.get("items").get(0).get("id").asText()))
                .andExpect(jsonPath("$.conflicts[0].startDate").value("2026-10-03"))
                .andExpect(jsonPath("$.conflicts[0].endDate").value("2026-10-05"));
        assertThat(read(rejected)).isEqualTo(before);
        mvc.perform(post("/api/v1/rentals/{id}/confirm", booked)).andExpect(status().isOk());
        assertThat(read(booked)).isEqualTo(reserved);
    }

    @Test
    void availabilityCheckReportsTheConflictsConfirmWouldRejectWithoutReserving() throws Exception {
        UUID booked = draft(first, "2026-10-03", "2026-10-05");
        rentals.confirm(booked);
        UUID overlapping = draft(first, "2026-10-05", "2026-10-07");
        maintenance.create(second, new MaintenancePeriodRequest(LocalDate.parse("2026-10-10"), LocalDate.parse("2026-10-12"), "Revisión"));
        JsonNode before = read(overlapping);
        mvc.perform(post("/api/v1/rentals/availability").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("items", List.of(
                        window(first, "2026-10-05", "2026-10-07"), window(second, "2026-10-11", "2026-10-11"))))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.conflicts.length()").value(2))
                .andExpect(jsonPath("$.conflicts[0].equipmentId").value(first.toString()))
                .andExpect(jsonPath("$.conflicts[0].source").value("RENTAL"))
                .andExpect(jsonPath("$.conflicts[0].referenceId").value(booked.toString()))
                .andExpect(jsonPath("$.conflicts[0].startDate").value("2026-10-03"))
                .andExpect(jsonPath("$.conflicts[0].endDate").value("2026-10-05"))
                .andExpect(jsonPath("$.conflicts[1].equipmentId").value(second.toString()))
                .andExpect(jsonPath("$.conflicts[1].source").value("MAINTENANCE"));
        assertThat(read(overlapping)).isEqualTo(before);
        // Drafts never occupy a machine, so the overlapping draft does not block a free window.
        mvc.perform(post("/api/v1/rentals/availability").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("items", List.of(window(first, "2026-10-06", "2026-10-08"))))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.conflicts.length()").value(0));
    }

    @Test
    void availabilityCheckRejectsInvalidWindowsAndUnknownMachines() throws Exception {
        mvc.perform(post("/api/v1/rentals/availability").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("items", List.of(window(first, "2026-10-07", "2026-10-05"))))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/rentals/availability").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("items", List.of()))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/rentals/availability").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("items", List.of(window(UUID.randomUUID(), "2026-10-05", "2026-10-07"))))))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @CsvSource({
        "2026-10-03,2026-10-05,true", "2026-10-02,2026-10-03,true",
        "2026-10-05,2026-10-06,true", "2026-10-04,2026-10-04,true",
        "2026-10-01,2026-10-07,true", "2026-10-01,2026-10-02,false",
        "2026-10-06,2026-10-07,false", "2026-10-03,2026-10-03,true"
    })
    void inclusiveDateBoundariesAreEnforced(String start, String end, boolean conflict) throws Exception {
        rentals.confirm(draft(first, "2026-10-03", "2026-10-05"));
        UUID proposed = draft(first, start, end);
        mvc.perform(post("/api/v1/rentals/{id}/confirm", proposed))
                .andExpect(conflict ? status().isConflict() : status().isOk());
    }

    @ParameterizedTest
    @CsvSource({"DRAFT,false", "RESERVED,true", "ACTIVE,true", "OVERDUE,true", "RETURNED,false", "CANCELLED,false"})
    void itemStatusDeterminesOccupancyIndependentlyOfHeader(String state, boolean conflict) throws Exception {
        UUID existing = draft(first, "2026-10-03", "2026-10-05");
        jdbc.update("update rental_items set status = ? where rental_id = ?", state, existing);
        UUID proposed = draft(first, "2026-10-04", "2026-10-06");
        mvc.perform(post("/api/v1/rentals/{id}/confirm", proposed))
                .andExpect(conflict ? status().isConflict() : status().isOk());
    }

    @ParameterizedTest
    @CsvSource({"ACTIVE,2026-10-02,true", "ACTIVE,2026-10-03,false", "OVERDUE,2026-10-05,true", "RESERVED,2026-10-02,false"})
    void overdueOccupancyIsOpenAndUsesHondurasDate(String state, String expected, boolean conflict) throws Exception {
        UUID existing = draft(first, "2026-10-01", expected);
        jdbc.update("update rental_items set status = ? where rental_id = ?", state, existing);
        UUID proposed = draft(first, "2027-01-01", "2027-01-02");
        var result = mvc.perform(post("/api/v1/rentals/{id}/confirm", proposed))
                .andExpect(conflict ? status().isConflict() : status().isOk());
        if (conflict) {
            JsonNode response = json.readTree(result.andReturn().getResponse().getContentAsString());
            assertThat(response.get("conflicts").get(0).get("endDate").isNull()).isTrue();
            assertThat(response.get("message").asText()).contains("hasta registrar devolución");
        }
    }

    @Test
    void actualReturnReleasesAnOtherwiseBlockingItem() throws Exception {
        UUID existing = draft(first, "2026-10-01", "2026-10-02");
        jdbc.update("update rental_items set status = 'OVERDUE', actual_return_date = '2026-10-03' where rental_id = ?", existing);
        mvc.perform(post("/api/v1/rentals/{id}/confirm", draft(first, "2026-10-04", "2026-10-05")))
                .andExpect(status().isOk());
        assertThat(read(existing).get("items").get(0).get("actualReturnDate").asText()).isEqualTo("2026-10-03");
    }

    @Test
    void conflictInOneMachineRollsBackAllItemsAndOtherMachinesCanBeBooked() throws Exception {
        rentals.confirm(draft(first, "2026-10-03", "2026-10-05"));
        UUID proposed = UUID.fromString(create("/api/v1/rentals", Map.of("clientId", client, "items", List.of(
                item(second, "2026-10-03", "2026-10-05"), item(first, "2026-10-03", "2026-10-05")))).get("id").asText());
        JsonNode before = read(proposed);
        mvc.perform(post("/api/v1/rentals/{id}/confirm", proposed)).andExpect(status().isConflict());
        assertThat(read(proposed)).isEqualTo(before);
        mvc.perform(post("/api/v1/rentals/{id}/confirm", draft(second, "2026-10-03", "2026-10-05")))
                .andExpect(status().isOk());
        mvc.perform(put("/api/v1/rentals/{id}", proposed).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("clientId", client, "items", List.of(item(first, "2026-10-04", "2026-10-05"))))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void extensionExclusionIgnoresOnlyItsOwnItemAndUsesCurrentEndDate() throws Exception {
        UUID existing = draft(first, "2026-10-03", "2026-10-05");
        rentals.confirm(existing);
        UUID ownItem = UUID.fromString(read(existing).get("items").get(0).get("id").asText());
        var window = new AvailabilityWindow(first, LocalDate.parse("2026-10-03"), LocalDate.parse("2026-10-08"), ownItem);
        new TransactionTemplate(transactionManager).executeWithoutResult(tx -> availability.requireAvailable(List.of(window), null));
        UUID other = draft(first, "2026-10-07", "2026-10-09");
        rentals.confirm(other);
        assertThatThrownBy(() -> new TransactionTemplate(transactionManager).executeWithoutResult(tx ->
                availability.requireAvailable(List.of(window), null))).isInstanceOf(AvailabilityConflictException.class);
        jdbc.update("update rental_items set expected_return_date = '2026-10-06' where id = ?", ownItem);
        mvc.perform(post("/api/v1/rentals/{id}/confirm", draft(first, "2026-10-06", "2026-10-06")))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.conflicts[0].endDate").value("2026-10-06"));
    }

    @Test
    void maintenanceCanBeEditedAndCancelledWithoutDeletingHistory() throws Exception {
        String url = maintenanceUrl(first);
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().json("[]"));
        JsonNode period = create(url, maintenanceBody("2026-10-03", "2026-10-05"));
        String detail = url + "/" + period.get("id").asText();
        UUID pending = draft(first, "2026-10-05", "2026-10-06");
        mvc.perform(post("/api/v1/rentals/{id}/confirm", pending)).andExpect(status().isConflict())
                .andExpect(jsonPath("$.conflicts[0].source").value("MAINTENANCE"))
                .andExpect(jsonPath("$.conflicts[0].referenceId").value(period.get("id").asText()));
        mvc.perform(put(detail).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(maintenanceBody("2026-10-04", "2026-10-06"))))
                .andExpect(status().isOk()).andExpect(jsonPath("$.createdAt").value(period.get("createdAt").asText()));
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(maintenanceBody("2026-10-06", "2026-10-07"))))
                .andExpect(status().isConflict());
        mvc.perform(delete(detail)).andExpect(status().isOk()).andExpect(jsonPath("$.cancelledAt").exists());
        String cancelled = mvc.perform(get(url)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].reason").value("Revisión"))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(delete(detail)).andExpect(status().isOk());
        assertThat(mvc.perform(get(url)).andReturn().getResponse().getContentAsString()).isEqualTo(cancelled);
        mvc.perform(put(detail).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(maintenanceBody("2026-10-07", "2026-10-08"))))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/rentals/{id}/confirm", pending)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select count(*) from maintenance_periods", Integer.class)).isEqualTo(1);
    }

    @Test
    void maintenanceCannotOverlapRentalsOrOtherMaintenanceAndFailedEditIsAtomic() throws Exception {
        rentals.confirm(draft(first, "2026-10-03", "2026-10-05"));
        String url = maintenanceUrl(first);
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(maintenanceBody("2026-10-05", "2026-10-05"))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.conflicts[0].source").value("RENTAL"));
        JsonNode period = create(url, maintenanceBody("2026-10-06", "2026-10-06"));
        String detail = url + "/" + period.get("id").asText();
        mvc.perform(put(detail).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(maintenanceBody("2026-10-05", "2026-10-06"))))
                .andExpect(status().isConflict());
        mvc.perform(get(url)).andExpect(jsonPath("$[0].startDate").value("2026-10-06"));
        JsonNode later = create(url, maintenanceBody("2026-10-08", "2026-10-09"));
        mvc.perform(put(detail).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(maintenanceBody("2026-10-07", "2026-10-08"))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.conflicts[0].referenceId").value(later.get("id").asText()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"reverse", "missingStart", "missingEnd", "blank", "long"})
    void invalidMaintenanceNeverPersists(String kind) throws Exception {
        Map<String, Object> body = new HashMap<>(maintenanceBody("2026-10-03", "2026-10-05"));
        switch (kind) {
            case "reverse" -> body.put("endDate", "2026-10-02");
            case "missingStart" -> body.remove("startDate");
            case "missingEnd" -> body.remove("endDate");
            case "blank" -> body.put("reason", "  ");
            case "long" -> body.put("reason", "a".repeat(2001));
        }
        mvc.perform(post(maintenanceUrl(first)).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("select count(*) from maintenance_periods", Integer.class)).isZero();
    }

    @Test
    void maintenanceMissingResourcesAndWrongMachineReturnNotFound() throws Exception {
        String missingMachine = maintenanceUrl(UUID.randomUUID());
        String body = json.writeValueAsString(maintenanceBody("2026-10-03", "2026-10-05"));
        mvc.perform(get(missingMachine)).andExpect(status().isNotFound());
        mvc.perform(post(missingMachine).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isNotFound());
        JsonNode period = create(maintenanceUrl(first), maintenanceBody("2026-10-03", "2026-10-05"));
        String wrong = maintenanceUrl(second) + "/" + period.get("id").asText();
        mvc.perform(put(wrong).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isNotFound());
        mvc.perform(delete(wrong)).andExpect(status().isNotFound());
        mvc.perform(delete(maintenanceUrl(first) + "/" + UUID.randomUUID())).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void concurrentReservationsWithReverseMachineOrderOnlyConfirmOne(boolean reverse) throws Exception {
        UUID owner = draftMachines(List.of(first, second));
        UUID waiter = draftMachines(reverse ? List.of(second, first) : List.of(first, second));
        blockedRace(() -> rentals.confirm(owner), () -> rentals.confirm(waiter), true);
        assertThat(read(owner).get("status").asText()).isEqualTo("RESERVED");
        assertThat(read(waiter).get("status").asText()).isEqualTo("DRAFT");
        assertThat(jdbc.queryForObject("select count(*) from rental_items where status = 'RESERVED'", Integer.class)).isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void reservationAndMaintenanceUseTheSameLock(boolean rentalFirst) throws Exception {
        UUID id = draft(first, "2026-10-03", "2026-10-05");
        Runnable reserve = () -> rentals.confirm(id);
        Runnable maintain = () -> maintenance.create(first,
                new MaintenancePeriodRequest(LocalDate.parse("2026-10-05"), LocalDate.parse("2026-10-06"), "Revisión"));
        blockedRace(rentalFirst ? reserve : maintain, rentalFirst ? maintain : reserve, true);
        assertThat(read(id).get("status").asText()).isEqualTo(rentalFirst ? "RESERVED" : "DRAFT");
        assertThat(jdbc.queryForObject("select count(*) from maintenance_periods", Integer.class)).isEqualTo(rentalFirst ? 0 : 1);
    }

    @Test
    void concurrentMaintenanceCreationOnlyAcceptsOne() throws Exception {
        Runnable create = () -> maintenance.create(first,
                new MaintenancePeriodRequest(LocalDate.parse("2026-10-03"), LocalDate.parse("2026-10-05"), "Revisión"));
        blockedRace(create, create, true);
        assertThat(jdbc.queryForObject("select count(*) from maintenance_periods", Integer.class)).isEqualTo(1);
    }

    @Test
    void confirmationRefreshesEquipmentLoadedBeforeAConcurrentStatusChange() throws Exception {
        UUID id = draft(first, "2026-10-03", "2026-10-05");
        blockedRace(() -> equipment.updateStatus(first, new EquipmentStatusUpdateRequest(
                com.inncosa.rentals.equipment.domain.EquipmentStatus.INACTIVE)), () -> {
            var previouslyLoaded = rentalRepository.findById(id).orElseThrow();
            assertThat(previouslyLoaded.getItems().get(0).getEquipment().getStatus())
                    .isEqualTo(com.inncosa.rentals.equipment.domain.EquipmentStatus.AVAILABLE);
            rentals.confirm(id);
        }, true);
        assertThat(read(id).get("status").asText()).isEqualTo("DRAFT");
    }

    @Test
    void cancellationAndConfirmationSerializeAndCancellationReleasesTheDates() throws Exception {
        UUID period = UUID.fromString(create(maintenanceUrl(first), maintenanceBody("2026-10-03", "2026-10-05"))
                .get("id").asText());
        UUID draft = draft(first, "2026-10-03", "2026-10-05");
        blockedRace(() -> maintenance.cancel(first, period), () -> rentals.confirm(draft), false);
        assertThat(read(draft).get("status").asText()).isEqualTo("RESERVED");
    }

    @Test
    void maintenanceEditAndReservationSerializeAndPreserveTheWinningInterval() throws Exception {
        UUID period = UUID.fromString(create(maintenanceUrl(first), maintenanceBody("2026-10-07", "2026-10-08"))
                .get("id").asText());
        UUID draft = draft(first, "2026-10-03", "2026-10-05");
        blockedRace(() -> rentals.confirm(draft), () -> maintenance.update(first, period,
                new MaintenancePeriodRequest(LocalDate.parse("2026-10-03"), LocalDate.parse("2026-10-05"), "Revisión")), true);
        mvc.perform(get(maintenanceUrl(first))).andExpect(jsonPath("$[0].startDate").value("2026-10-07"));
    }

    @Test
    void inactiveEquipmentChangeAndReservationSerialize() throws Exception {
        UUID draft = draft(first, "2026-10-03", "2026-10-05");
        blockedRace(() -> equipment.markInactive(first), () -> rentals.confirm(draft), true);
        assertThat(read(draft).get("status").asText()).isEqualTo("DRAFT");
    }

    private UUID draftMachines(List<UUID> machines) throws Exception {
        return UUID.fromString(create("/api/v1/rentals", Map.of("clientId", client, "items",
                machines.stream().map(machine -> item(machine, "2026-10-03", "2026-10-05")).toList())).get("id").asText());
    }

    // Hold a successful writer's transaction open, then prove PostgreSQL blocks the competing writer.
    private void blockedRace(Runnable ownerAction, Runnable waiterAction, boolean conflict) throws Exception {
        CountDownLatch held = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger waiterPid = new AtomicInteger();
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<?> owner = workers.submit(() -> new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
                ownerAction.run();
                held.countDown();
                await(release);
            }));
            assertThat(held.await(10, TimeUnit.SECONDS)).isTrue();
            Future<?> waiter = workers.submit(() -> new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
                waiterPid.set(jdbc.queryForObject("select pg_backend_pid()", Integer.class));
                waiterAction.run();
            }));
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            boolean blocked = false;
            while (System.nanoTime() < deadline && !waiter.isDone()) {
                blocked = Boolean.TRUE.equals(jdbc.queryForObject(
                        "select exists(select 1 from pg_stat_activity where pid = ? and wait_event_type = 'Lock' and cardinality(pg_blocking_pids(pid)) > 0)",
                        Boolean.class, waiterPid.get()));
                if (blocked) break;
                Thread.sleep(20);
            }
            assertThat(blocked).as("competing writer waits on a real PostgreSQL lock").isTrue();
            release.countDown();
            owner.get(10, TimeUnit.SECONDS);
            if (conflict) assertThatThrownBy(() -> waiter.get(10, TimeUnit.SECONDS))
                    .isInstanceOf(ExecutionException.class).hasCauseInstanceOf(ConflictException.class);
            else waiter.get(10, TimeUnit.SECONDS);
        } finally {
            release.countDown();
            workers.shutdownNow();
            assertThat(workers.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    private static void await(CountDownLatch latch) {
        try { if (!latch.await(15, TimeUnit.SECONDS)) throw new AssertionError("Timed out waiting for transaction"); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new AssertionError(e); }
    }

    private String maintenanceUrl(UUID id) { return "/api/v1/equipment/" + id + "/maintenance-periods"; }
    private Map<String, Object> maintenanceBody(String start, String end) {
        return Map.of("startDate", start, "endDate", end, "reason", " Revisión ");
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TimeConfig {
        @Bean @Primary Clock fixedClock() {
            // UTC Oct 4 is still Oct 3 in Honduras; prevents date-dependent tests.
            return Clock.fixed(Instant.parse("2026-10-04T00:30:00Z"), ZoneOffset.UTC);
        }
    }

    private UUID machine(String name) throws Exception {
        return UUID.fromString(create("/api/v1/equipment", Map.of("name", name, "description", "Equipo de prueba")).get("id").asText());
    }
    private UUID draft(UUID machine, String start, String end) throws Exception {
        return UUID.fromString(create("/api/v1/rentals", Map.of("clientId", client,
                "items", List.of(item(machine, start, end)))).get("id").asText());
    }
    private Map<String, Object> item(UUID machine, String start, String end) {
        // FIXED keeps free dates, so tests can book any window.
        return Map.of("equipmentId", machine, "pricingType", "FIXED", "unitPrice", 100,
                "quantity", 1, "startDate", start, "expectedReturnDate", end);
    }
    private Map<String, Object> window(UUID machine, String start, String end) {
        return Map.of("equipmentId", machine, "startDate", start, "expectedReturnDate", end);
    }
    private JsonNode create(String url, Object body) throws Exception {
        return json.readTree(mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }
    private JsonNode read(UUID id) throws Exception {
        return json.readTree(mvc.perform(get("/api/v1/rentals/{id}", id)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());
    }
}
