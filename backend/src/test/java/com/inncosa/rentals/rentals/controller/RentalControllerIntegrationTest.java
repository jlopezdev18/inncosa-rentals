package com.inncosa.rentals.rentals.controller;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.startsWith;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inncosa.rentals.rentals.domain.PricingType;
import com.inncosa.rentals.rentals.dto.*;
import com.inncosa.rentals.rentals.repository.RentalRepository;
import com.inncosa.rentals.rentals.service.RentalService;
import com.inncosa.rentals.shared.error.ConflictException;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

// Keep this database-writing suite separate from cached contexts of earlier container suites.
@SpringBootTest(properties = "app.security.public-rentals-api=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RentalControllerIntegrationTest extends AbstractPostgresIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired RentalService service;
    @Autowired RentalRepository repository;
    @Autowired PlatformTransactionManager transactionManager;
    private final ObjectMapper json = new ObjectMapper();
    private UUID client;
    private UUID first;
    private UUID second;

    @BeforeEach
    void seed() throws Exception {
        // TRUNCATE is confined to this suite's disposable Testcontainers database; cascade clears payments.
        jdbc.execute("truncate table audit_logs, clients, equipment, rentals, rental_items cascade");
        client = UUID.fromString(create("/api/v1/clients", Map.of("name", "Ana", "identityNumber", "001", "phone", "9999-0000")).get("id").asText());
        first = machine("Taladro");
        second = machine("Mezcladora");
    }

    @Test
    void draftWithTwoMachinesCanBeEditedConfirmedAndReadWithHistoricalPrices() throws Exception {
        UUID id = newRental();
        mvc.perform(get("/api/v1/rentals/{id}", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.currency").value("HNL"))
                .andExpect(jsonPath("$.subtotal").value(1270.35))
                .andExpect(jsonPath("$.items[0].agreedPrice").value(370.35))
                .andExpect(jsonPath("$.items[1].pricingType").value("WEEKLY"))
                .andExpect(jsonPath("$.createdBy").value("system"));
        JsonNode original = read(id);
        Map<String, Object> edited = request();
        itemList(edited).get(0).put("quantity", 4);
        itemList(edited).get(0).put("expectedReturnDate", "2026-10-07");
        mvc.perform(put("/api/v1/rentals/{id}", id).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(edited)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.subtotal").value(1393.80));
        assertThat(read(id).get("createdAt")).isEqualTo(original.get("createdAt"));
        assertThat(jdbc.queryForObject("select count(*) from rental_items where rental_id = ?", Integer.class, id)).isEqualTo(2);
        mvc.perform(post("/api/v1/rentals/{id}/confirm", id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESERVED"))
                .andExpect(jsonPath("$.items[0].status").value("RESERVED"))
                .andExpect(jsonPath("$.items[1].status").value("RESERVED"));
        JsonNode confirmed = read(id);
        mvc.perform(post("/api/v1/rentals/{id}/confirm", id)).andExpect(status().isOk());
        assertThat(read(id)).isEqualTo(confirmed);
        mvc.perform(put("/api/v1/rentals/{id}", id).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request())))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/v1/equipment/{id}", first).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"Taladro actualizado\",\"description\":\"Otra descripción\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/rentals/{id}", id)).andExpect(jsonPath("$.subtotal").value(1393.80))
                .andExpect(jsonPath("$.items[0].unitPrice").value(123.45))
                .andExpect(jsonPath("$.items[0].agreedPrice").value(493.80));
        mvc.perform(get("/api/v1/equipment/{id}", first)).andExpect(jsonPath("$.status").value("AVAILABLE"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"client", "empty", "nullItem", "duplicate", "zeroPrice", "negativePrice", "decimals", "zeroQuantity", "fractionQuantity", "missingPrice", "bothPrices", "zeroTotal", "fixedQuantity", "dates", "datesNotMatchingQuantity", "missingDates", "enum", "missingEquipment"})
    void invalidCreationAndUpdateNeverChangePersistedData(String kind) throws Exception {
        UUID id = newRental();
        JsonNode before = read(id);
        Map<String, Object> invalid = request();
        Map<String, Object> item = itemList(invalid).get(0);
        switch (kind) {
            case "client" -> invalid.put("clientId", null);
            case "empty" -> invalid.put("items", List.of());
            case "nullItem" -> invalid.put("items", Collections.singletonList(null));
            case "duplicate" -> itemList(invalid).get(1).put("equipmentId", first.toString());
            case "zeroPrice" -> item.put("unitPrice", 0);
            case "negativePrice" -> item.put("unitPrice", -1);
            case "decimals" -> item.put("unitPrice", "1.001");
            case "zeroQuantity" -> item.put("quantity", 0);
            case "fractionQuantity" -> item.put("quantity", 1.5);
            case "missingPrice" -> item.remove("unitPrice");
            case "bothPrices" -> item.put("agreedPrice", "500.00");
            case "zeroTotal" -> { item.remove("unitPrice"); item.put("agreedPrice", 0); }
            case "fixedQuantity" -> item.put("pricingType", "FIXED");
            case "dates" -> item.put("expectedReturnDate", "2026-10-01");
            case "datesNotMatchingQuantity" -> item.put("expectedReturnDate", "2026-10-05");
            case "missingDates" -> item.remove("startDate");
            case "enum" -> item.put("pricingType", "OTHER");
            case "missingEquipment" -> item.remove("equipmentId");
            default -> throw new AssertionError(kind);
        }
        String body = json.writeValueAsString(invalid);
        mvc.perform(post("/api/v1/rentals").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/rentals/{id}", id).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
        assertThat(read(id)).isEqualTo(before);
        assertThat(jdbc.queryForObject("select count(*) from rentals", Integer.class)).isEqualTo(1);
    }

    @ParameterizedTest
    @ValueSource(strings = {"INACTIVE", "MAINTENANCE"})
    void unavailableMachinesRejectSaveAndConfirmationAtomically(String state) throws Exception {
        UUID id = newRental();
        JsonNode before = read(id);
        jdbc.update("update equipment set status = ? where id = ?", state, second);
        mvc.perform(post("/api/v1/rentals").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request())))
                .andExpect(status().isConflict());
        mvc.perform(put("/api/v1/rentals/{id}", id).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request())))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/rentals/{id}/confirm", id)).andExpect(status().isConflict());
        assertThat(read(id)).isEqualTo(before);
    }

    @Test
    void missingReferencesAndRentalsReturnNotFound() throws Exception {
        Map<String, Object> body = request();
        body.put("clientId", UUID.randomUUID().toString());
        mvc.perform(post("/api/v1/rentals").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body))).andExpect(status().isNotFound());
        body = request();
        itemList(body).get(1).put("equipmentId", UUID.randomUUID().toString());
        mvc.perform(post("/api/v1/rentals").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body))).andExpect(status().isNotFound());
        UUID missing = UUID.randomUUID();
        mvc.perform(get("/api/v1/rentals/{id}", missing)).andExpect(status().isNotFound());
        mvc.perform(put("/api/v1/rentals/{id}", missing).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(request()))).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/rentals/{id}/confirm", missing)).andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("select count(*) from rentals", Integer.class)).isZero();
    }

    @Test
    void listIsNewestFirstAndSameDayFixedRentalIsValid() throws Exception {
        mvc.perform(get("/api/v1/rentals")).andExpect(status().isOk()).andExpect(content().json("[]"));
        UUID older = newRental();
        jdbc.update("update rentals set created_at = created_at - interval '1 day' where id = ?", older);
        Map<String, Object> fixed = request();
        Map<String, Object> item = itemList(fixed).get(0);
        item.put("pricingType", "FIXED");
        item.put("quantity", 1);
        item.put("expectedReturnDate", item.get("startDate"));
        UUID newer = UUID.fromString(create("/api/v1/rentals", fixed).get("id").asText());
        mvc.perform(get("/api/v1/rentals")).andExpect(jsonPath("$[0].id").value(newer.toString()))
                .andExpect(jsonPath("$[1].id").value(older.toString()));
    }

    @Test
    void totalValueIsKeptAndQuantityComesFromTheDates() throws Exception {
        Map<String, Object> body = request();
        Map<String, Object> item = itemList(body).get(0);
        item.remove("unitPrice");
        item.remove("quantity");
        item.put("agreedPrice", "1000.00");
        item.put("startDate", "2026-10-03");
        item.put("expectedReturnDate", "2026-10-06");
        Map<String, Object> weekly = itemList(body).get(1);
        weekly.remove("unitPrice");
        weekly.remove("quantity");
        weekly.put("agreedPrice", "700.00");
        weekly.put("expectedReturnDate", "2026-10-14");
        UUID id = UUID.fromString(create("/api/v1/rentals", body).get("id").asText());
        mvc.perform(get("/api/v1/rentals/{id}", id))
                .andExpect(jsonPath("$.items[0].quantity").value(3))
                .andExpect(jsonPath("$.items[0].agreedPrice").value(1000.00))
                .andExpect(jsonPath("$.items[0].unitPrice").value(333.34))
                .andExpect(jsonPath("$.items[1].quantity").value(2))
                .andExpect(jsonPath("$.items[1].agreedPrice").value(700.00))
                .andExpect(jsonPath("$.subtotal").value(1700.00));
    }

    @Test
    void initialPaymentsAreSavedWithTheRentalAndCanCombineMethods() throws Exception {
        Map<String, Object> body = request(); // subtotal 1270.35
        body.put("payments", List.of(
                payment("300.00", "CASH"), payment("200.00", "PAYMENT_LINK"), payment("770.35", "CREDIT")));
        JsonNode created = create("/api/v1/rentals", body);
        // The create response itself must carry the payments: the UI shows it without refetching.
        assertThat(created.get("payments")).hasSize(3);
        assertThat(created.get("totalPaid").decimalValue()).isEqualByComparingTo("500.00");
        assertThat(created.get("pendingBalance").decimalValue()).isEqualByComparingTo("770.35");
        UUID id = UUID.fromString(created.get("id").asText());
        mvc.perform(get("/api/v1/rentals/{id}", id))
                .andExpect(jsonPath("$.payments.length()").value(3))
                .andExpect(jsonPath("$.totalPaid").value(500.00))
                .andExpect(jsonPath("$.pendingBalance").value(770.35))
                .andExpect(jsonPath("$.financialStatus").value("PARTIALLY_PAID"));
    }

    @Test
    void invalidInitialPaymentRollsBackTheWholeRental() throws Exception {
        Map<String, Object> body = request();
        body.put("payments", List.of(payment("1000.00", "CASH"), payment("500.00", "CARD")));
        mvc.perform(post("/api/v1/rentals").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("select count(*) from rentals", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from payments", Integer.class)).isZero();

        UUID id = newRental();
        Map<String, Object> edit = request();
        edit.put("payments", List.of(payment("10.00", "CASH")));
        mvc.perform(put("/api/v1/rentals/{id}", id).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(edit)))
                .andExpect(status().isBadRequest());
    }

    private Map<String, Object> payment(String amount, String method) {
        return Map.of("requestId", UUID.randomUUID().toString(), "amount", amount, "paymentMethod", method,
                "paymentDate", "2026-10-03");
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void editAndConfirmAreSerializedOnTheSameRental(boolean confirmFirst) throws Exception {
        UUID id = newRental();
        RentalRequest edit = new RentalRequest(client, List.of(new RentalItemRequest(first, PricingType.MONTHLY,
                new BigDecimal("800.25"), new BigDecimal("2"), LocalDate.of(2026, 10, 3), LocalDate.of(2026, 12, 3), null)));
        CountDownLatch held = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        CountDownLatch started = new CountDownLatch(1);
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<?> owner = workers.submit(() -> new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
                repository.findForUpdate(id).orElseThrow();
                if (confirmFirst) service.confirm(id); else service.update(id, edit);
                held.countDown();
                await(release);
            }));
            assertThat(held.await(10, TimeUnit.SECONDS)).isTrue();
            Future<?> waiter = workers.submit(() -> {
                started.countDown();
                if (confirmFirst) service.update(id, edit); else service.confirm(id);
            });
            assertThat(started.await(10, TimeUnit.SECONDS)).isTrue();
            assertThatThrownBy(() -> waiter.get(300, TimeUnit.MILLISECONDS)).isInstanceOf(TimeoutException.class);
            release.countDown();
            owner.get(10, TimeUnit.SECONDS);
            if (confirmFirst) {
                assertThatThrownBy(() -> waiter.get(10, TimeUnit.SECONDS))
                        .isInstanceOf(ExecutionException.class).hasCauseInstanceOf(ConflictException.class);
            } else {
                waiter.get(10, TimeUnit.SECONDS);
                assertThat(read(id).get("subtotal").decimalValue()).isEqualByComparingTo("1600.50");
            }
            assertThat(read(id).get("status").asText()).isEqualTo("RESERVED");
        } finally {
            release.countDown();
            workers.shutdownNow();
            assertThat(workers.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
        }
    }

    private static void await(CountDownLatch latch) {
        try { if (!latch.await(10, TimeUnit.SECONDS)) throw new AssertionError("Timed out waiting for transaction"); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new AssertionError(e); }
    }
    private UUID machine(String name) throws Exception {
        return UUID.fromString(create("/api/v1/equipment", Map.of("name", name, "description", "Equipo de prueba")).get("id").asText());
    }
    private UUID newRental() throws Exception { return UUID.fromString(create("/api/v1/rentals", request()).get("id").asText()); }
    private JsonNode create(String url, Object body) throws Exception {
        return json.readTree(mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isCreated()).andExpect(header().string("Location", startsWith(url + "/")))
                .andReturn().getResponse().getContentAsString());
    }
    private JsonNode read(UUID id) throws Exception {
        return json.readTree(mvc.perform(get("/api/v1/rentals/{id}", id)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }
    private Map<String, Object> request() {
        Map<String, Object> firstItem = new HashMap<>(Map.of("equipmentId", first.toString(), "pricingType", "DAILY", "unitPrice", "123.45",
                "quantity", 3, "startDate", "2026-10-03", "expectedReturnDate", "2026-10-06"));
        Map<String, Object> secondItem = new HashMap<>(Map.of("equipmentId", second.toString(), "pricingType", "WEEKLY", "unitPrice", "450.00",
                "quantity", 2, "startDate", "2026-10-04", "expectedReturnDate", "2026-10-18"));
        return new HashMap<>(Map.of("clientId", client.toString(), "items", new ArrayList<>(List.of(firstItem, secondItem))));
    }
    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> itemList(Map<String, Object> request) {
        return (List<Map<String, Object>>) request.get("items");
    }
}
