package com.inncosa.rentals.rentals.controller;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import com.inncosa.rentals.payments.dto.*;
import com.inncosa.rentals.payments.domain.PaymentMethod;
import com.inncosa.rentals.payments.service.PaymentService;
import com.inncosa.rentals.rentals.dto.RentalExtensionRequest;
import com.inncosa.rentals.rentals.service.RentalExtensionService;
import com.inncosa.rentals.rentals.service.RentalService;
import com.inncosa.rentals.shared.error.ConflictException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;

@SpringBootTest(properties = "app.security.public-rentals-api=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(RentalFinanceIntegrationTest.TimeConfig.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RentalFinanceIntegrationTest extends AbstractPostgresIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PaymentService payments;
    @Autowired RentalExtensionService extensions;
    @Autowired RentalService rentals;
    @Autowired PlatformTransactionManager transactionManager;
    final ObjectMapper json = new ObjectMapper();
    UUID client;
    UUID machine;

    @BeforeEach
    void seed() throws Exception {
        // TRUNCATE is confined to this suite's disposable Testcontainers database.
        jdbc.execute("truncate table audit_logs, clients, equipment, rentals, rental_items cascade");
        client = UUID.fromString(create("/api/v1/clients", Map.of("name", "Ana", "identityNumber", "001", "phone", "9999-0000")).get("id").asText());
        machine = UUID.fromString(create("/api/v1/equipment", Map.of("name", "Taladro", "description", "Prueba")).get("id").asText());
    }

    @Test
    void advancePartialAndLaterSettlementRecalculateBalanceAndVoidingPreservesHistory() throws Exception {
        JsonNode rental = draft("2026-12-01", "2026-12-03");
        String url = rentalUrl(rental);
        JsonNode advance = create(url + "/payments", payment("30.25", "CASH"));
        mvc.perform(get(url)).andExpect(jsonPath("$.grandTotal").value(100))
                .andExpect(jsonPath("$.totalPaid").value(30.25))
                .andExpect(jsonPath("$.pendingBalance").value(69.75))
                .andExpect(jsonPath("$.financialStatus").value("PARTIALLY_PAID"));
        mvc.perform(post(url + "/confirm")).andExpect(status().isOk());
        create(url + "/payments", payment("19.75", "TRANSFER"));
        mvc.perform(get(url)).andExpect(jsonPath("$.totalPaid").value(50)).andExpect(jsonPath("$.pendingBalance").value(50));
        jdbc.update("update rentals set status = 'RETURNED' where id = ?", UUID.fromString(rental.get("id").asText()));
        create(url + "/payments", payment("50", "CARD"));
        mvc.perform(get(url)).andExpect(jsonPath("$.financialStatus").value("PAID")).andExpect(jsonPath("$.pendingBalance").value(0));
        mvc.perform(post(url + "/payments/" + advance.get("id").asText() + "/void").with(admin())
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\" Error de registro \"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("VOIDED"))
                .andExpect(jsonPath("$.voidReason").value("Error de registro"));
        mvc.perform(get(url)).andExpect(jsonPath("$.totalPaid").value(69.75))
                .andExpect(jsonPath("$.pendingBalance").value(30.25))
                .andExpect(jsonPath("$.payments.length()").value(3));
    }

    @Test
    void extensionRetainsOriginalAgreementAndHistoryAndReopensPaidBalance() throws Exception {
        JsonNode rental = draft("2026-12-01", "2026-12-03");
        String url = rentalUrl(rental);
        mvc.perform(post(url + "/confirm")).andExpect(status().isOk());
        create(url + "/payments", payment("100", "CASH"));
        String itemId = rental.get("items").get(0).get("id").asText();
        create(url + "/items/" + itemId + "/extensions", extension("2026-12-05", "25.50"));
        mvc.perform(get(url)).andExpect(jsonPath("$.subtotal").value(100))
                .andExpect(jsonPath("$.extensionTotal").value(25.50))
                .andExpect(jsonPath("$.grandTotal").value(125.50))
                .andExpect(jsonPath("$.totalPaid").value(100))
                .andExpect(jsonPath("$.pendingBalance").value(25.50))
                .andExpect(jsonPath("$.financialStatus").value("PARTIALLY_PAID"))
                .andExpect(jsonPath("$.items[0].expectedReturnDate").value("2026-12-05"))
                .andExpect(jsonPath("$.items[0].extensions[0].previousReturnDate").value("2026-12-03"))
                .andExpect(jsonPath("$.items[0].extensions[0].reason").value("Trabajo pendiente"))
                .andExpect(jsonPath("$.items[0].agreedPrice").value(100));
    }

    @Test
    void creditDoesNotCountAsReceivedAndCanBeSettledByRealPayments() throws Exception {
        String url = rentalUrl(draft("2026-12-01", "2026-12-03"));
        create(url + "/payments", payment("100", "CREDIT"));
        mvc.perform(get(url)).andExpect(jsonPath("$.totalPaid").value(0))
                .andExpect(jsonPath("$.pendingBalance").value(100)).andExpect(jsonPath("$.financialStatus").value("CREDIT_PENDING"));
        create(url + "/payments", payment("40", "CASH"));
        mvc.perform(get(url)).andExpect(jsonPath("$.financialStatus").value("PARTIALLY_PAID"));
        create(url + "/payments", payment("60", "TRANSFER"));
        mvc.perform(get(url)).andExpect(jsonPath("$.financialStatus").value("PAID"));
    }

    @Test
    void paymentRetriesAreIdempotentAndOverpaymentsAndSilentDeletesAreRejected() throws Exception {
        String url = rentalUrl(draft("2026-12-01", "2026-12-03"));
        var body = payment("80", "CASH");
        JsonNode paid = create(url + "/payments", body);
        mvc.perform(get(url + "/payments/" + paid.get("id").asText())).andExpect(status().isOk());
        assertThat(create(url + "/payments", body)).isEqualTo(paid);
        body.put("amount", "10");
        mvc.perform(post(url + "/payments").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isConflict());
        mvc.perform(post(url + "/payments").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(payment("20.01", "CARD"))))
                .andExpect(status().isConflict());
        mvc.perform(delete(url + "/payments/" + paid.get("id").asText())).andExpect(status().isMethodNotAllowed());
        mvc.perform(get(url + "/payments")).andExpect(jsonPath("$.length()").value(1));
        mvc.perform(get(url)).andExpect(jsonPath("$.totalPaid").value(80)).andExpect(jsonPath("$.pendingBalance").value(20));
    }

    @Test
    void voidIsAuditedOnceAndCorrectionRequiresANewRecord() throws Exception {
        String url = rentalUrl(draft("2026-12-01", "2026-12-03"));
        var body = payment("70", "CASH");
        JsonNode paid = create(url + "/payments", body);
        String voidUrl = url + "/payments/" + paid.get("id").asText() + "/void";
        mvc.perform(post(voidUrl).with(admin()).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"  \"}"))
                .andExpect(status().isBadRequest());
        String request = "{\"reason\":\"Corregir importe\"}";
        mvc.perform(post(voidUrl).with(admin()).contentType(MediaType.APPLICATION_JSON).content(request)).andExpect(status().isOk());
        var audit = jdbc.queryForMap("select * from audit_logs where action = 'VOID'");
        assertThat(json.readTree(audit.get("previous_values").toString()).get("status").asText()).isEqualTo("RECORDED");
        assertThat(json.readTree(audit.get("new_values").toString()).get("status").asText()).isEqualTo("VOIDED");
        assertThat(audit.get("actor")).isEqualTo("admin");
        assertThat(audit.values().toString()).doesNotContain("Corregir importe");
        mvc.perform(post(voidUrl).with(admin()).contentType(MediaType.APPLICATION_JSON).content(request)).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select count(*) from audit_logs where action = 'VOID'", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from payment_void_audits", Integer.class)).isZero();
        mvc.perform(post(voidUrl).with(admin()).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Otra\"}"))
                .andExpect(status().isConflict());
        assertThat(create(url + "/payments", body).get("status").asText()).isEqualTo("VOIDED");
        mvc.perform(get(url)).andExpect(jsonPath("$.financialStatus").value("UNPAID"));
        create(url + "/payments", payment("65", "CASH"));
        mvc.perform(get(url)).andExpect(jsonPath("$.totalPaid").value(65)).andExpect(jsonPath("$.payments.length()").value(2));
    }

    @ParameterizedTest
    @ValueSource(strings = {"zero", "negative", "fraction", "huge", "missingAmount", "missingDate", "missingRequest", "invalidMethod", "longReference", "longNotes"})
    void invalidPaymentsNeverPersist(String kind) throws Exception {
        String url = rentalUrl(draft("2026-12-01", "2026-12-03"));
        var body = payment("50", "CASH");
        switch (kind) {
            case "zero" -> body.put("amount", "0");
            case "negative" -> body.put("amount", "-1");
            case "fraction" -> body.put("amount", "1.001");
            case "huge" -> body.put("amount", "1000000000000000000000");
            case "missingAmount" -> body.remove("amount");
            case "missingDate" -> body.remove("paymentDate");
            case "missingRequest" -> body.remove("requestId");
            case "invalidMethod" -> body.put("paymentMethod", "BOGUS");
            case "longReference" -> body.put("reference", "a".repeat(201));
            case "longNotes" -> body.put("notes", "a".repeat(2001));
        }
        mvc.perform(post(url + "/payments").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("select count(*) from payments", Integer.class)).isZero();
    }

    @Test
    void paymentsProtectDraftAgreementUntilVoidedAndCancelledRentalsRejectNewPayments() throws Exception {
        JsonNode rental = draft("2026-12-01", "2026-12-03");
        String url = rentalUrl(rental);
        JsonNode paid = create(url + "/payments", payment("20", "CASH"));
        var replacement = Map.of("clientId", client, "items", List.of(Map.of("equipmentId", machine,
                "pricingType", "FIXED", "unitPrice", 10, "quantity", 1, "startDate", "2026-12-01", "expectedReturnDate", "2026-12-03")));
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(replacement))).andExpect(status().isConflict());
        mvc.perform(post(url + "/payments/" + paid.get("id").asText() + "/void").with(admin()).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Cambiar acuerdo\"}"))
                .andExpect(status().isOk());
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(replacement))).andExpect(status().isOk())
                .andExpect(jsonPath("$.grandTotal").value(10)).andExpect(jsonPath("$.pendingBalance").value(10));
        jdbc.update("update rentals set status = 'CANCELLED' where id = ?", UUID.fromString(rental.get("id").asText()));
        mvc.perform(post(url + "/payments").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(payment("5", "CASH"))))
                .andExpect(status().isConflict());
    }

    @Test
    void multipleExtensionsIncludingZeroCostRetainHistoryAndUpdatedOccupancy() throws Exception {
        JsonNode rental = draft("2026-12-01", "2026-12-03");
        String url = rentalUrl(rental);
        mvc.perform(post(url + "/confirm")).andExpect(status().isOk());
        String extUrl = url + "/items/" + rental.get("items").get(0).get("id").asText() + "/extensions";
        var body = extension("2026-12-05", "25.50");
        JsonNode first = create(extUrl, body);
        mvc.perform(get(extUrl + "/" + first.get("id").asText())).andExpect(status().isOk());
        create(extUrl, extension("2026-12-06", "0"));
        assertThat(create(extUrl, body)).isEqualTo(first);
        body.put("additionalPrice", "1");
        mvc.perform(post(extUrl).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body))).andExpect(status().isConflict());
        mvc.perform(get(extUrl)).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get(url)).andExpect(jsonPath("$.items[0].expectedReturnDate").value("2026-12-06"))
                .andExpect(jsonPath("$.items[0].extensions[1].previousReturnDate").value("2026-12-05"))
                .andExpect(jsonPath("$.grandTotal").value(125.50));
        String blocked = rentalUrl(draft("2026-12-06", "2026-12-07"));
        mvc.perform(post(blocked + "/confirm")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.conflicts[0].endDate").value("2026-12-06"));
        mvc.perform(post(rentalUrl(draft("2026-12-07", "2026-12-08")) + "/confirm")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"RENTAL", "MAINTENANCE"})
    void extensionConflictIsInclusiveAndLeavesDatesHistoryAndBalanceUnchanged(String source) throws Exception {
        JsonNode rental = draft("2026-12-01", "2026-12-03");
        String url = rentalUrl(rental);
        mvc.perform(post(url + "/confirm")).andExpect(status().isOk());
        if (source.equals("RENTAL")) mvc.perform(post(rentalUrl(draft("2026-12-05", "2026-12-07")) + "/confirm")).andExpect(status().isOk());
        else create("/api/v1/equipment/" + machine + "/maintenance-periods", Map.of("startDate", "2026-12-05", "endDate", "2026-12-07", "reason", "Revisión"));
        JsonNode before = read(url);
        String extUrl = url + "/items/" + rental.get("items").get(0).get("id").asText() + "/extensions";
        mvc.perform(post(extUrl).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(extension("2026-12-05", "30"))))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.conflicts[0].source").value(source))
                .andExpect(jsonPath("$.conflicts[0].equipmentId").value(machine.toString()));
        assertThat(read(url)).isEqualTo(before);
        assertThat(jdbc.queryForObject("select count(*) from rental_extensions", Integer.class)).isZero();
        create(extUrl, extension("2026-12-04", "10"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"same", "earlier", "missingDate", "missingPrice", "negative", "fraction", "blankReason", "longReason", "missingRequest"})
    void invalidExtensionsNeverChangeTheAgreement(String kind) throws Exception {
        JsonNode rental = draft("2026-12-01", "2026-12-03");
        String url = rentalUrl(rental);
        mvc.perform(post(url + "/confirm")).andExpect(status().isOk());
        var body = extension("2026-12-05", "25");
        switch (kind) {
            case "same" -> body.put("newReturnDate", "2026-12-03");
            case "earlier" -> body.put("newReturnDate", "2026-12-02");
            case "missingDate" -> body.remove("newReturnDate");
            case "missingPrice" -> body.remove("additionalPrice");
            case "negative" -> body.put("additionalPrice", "-1");
            case "fraction" -> body.put("additionalPrice", "0.001");
            case "blankReason" -> { body.put("additionalPrice", "0"); body.put("reason", "  "); }
            case "longReason" -> body.put("reason", "a".repeat(2001));
            case "missingRequest" -> body.remove("requestId");
        }
        JsonNode before = read(url);
        mvc.perform(post(url + "/items/" + rental.get("items").get(0).get("id").asText() + "/extensions")
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body))).andExpect(status().isBadRequest());
        assertThat(read(url)).isEqualTo(before);
    }

    @ParameterizedTest
    @ValueSource(strings = {"DRAFT", "RETURNED", "CANCELLED", "ACTUAL_RETURN", "INACTIVE", "MAINTENANCE"})
    void extensionsRejectClosedDraftReturnedOrUnusableEquipment(String kind) throws Exception {
        JsonNode rental = draft("2026-12-01", "2026-12-03");
        UUID rentalId = UUID.fromString(rental.get("id").asText());
        UUID itemId = UUID.fromString(rental.get("items").get(0).get("id").asText());
        String url = rentalUrl(rental);
        if (!kind.equals("DRAFT")) mvc.perform(post(url + "/confirm")).andExpect(status().isOk());
        switch (kind) {
            case "RETURNED", "CANCELLED" -> jdbc.update("update rental_items set status = ? where id = ?", kind, itemId);
            case "ACTUAL_RETURN" -> jdbc.update("update rental_items set actual_return_date = '2026-12-03' where id = ?", itemId);
            case "INACTIVE", "MAINTENANCE" -> jdbc.update("update equipment set status = ? where id = ?", kind, machine);
        }
        mvc.perform(post(url + "/items/" + itemId + "/extensions").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(extension("2026-12-05", "10")))).andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("select count(*) from rental_extensions", Integer.class)).isZero();
        assertThat(read(url).get("id").asText()).isEqualTo(rentalId.toString());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ACTIVE", "OVERDUE"})
    void activeAndOverdueItemsCanBeExtended(String state) throws Exception {
        JsonNode rental = draft("2026-09-01", "2026-09-03");
        UUID rentalId = UUID.fromString(rental.get("id").asText());
        String url = rentalUrl(rental);
        jdbc.update("update rentals set status = ? where id = ?", state, rentalId);
        jdbc.update("update rental_items set status = ? where rental_id = ?", state, rentalId);
        create(url + "/items/" + rental.get("items").get(0).get("id").asText() + "/extensions", extension("2026-12-05", "10"));
        mvc.perform(get(url)).andExpect(jsonPath("$.items[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.status").value("ACTIVE")).andExpect(jsonPath("$.grandTotal").value(110));
        mvc.perform(post(rentalUrl(draft("2026-12-06", "2026-12-07")) + "/confirm")).andExpect(status().isOk());
    }

    @Test
    void recordingAndVoidingUseTheServerAuthenticatedActor() throws Exception {
        String url = rentalUrl(draft("2026-12-01", "2026-12-03"));
        var body = payment("10", "CASH");
        body.put("createdBy", "forged-browser-user");
        JsonNode paid = json.readTree(mvc.perform(post(url + "/payments").with(user("operador"))
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.createdBy").value("operador"))
                .andReturn().getResponse().getContentAsString());
        mvc.perform(post(url + "/payments/" + paid.get("id").asText() + "/void").with(admin("administrador"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Error\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.voidedBy").value("administrador"));
        assertThat(jdbc.queryForObject("select actor from audit_logs where action = 'VOID'", String.class)).isEqualTo("administrador");
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-10-02", "2026-10-03"})
    void extendingOverdueToTodayUsesHondurasDateAndPastExtensionsRemainOverdue(String newEnd) throws Exception {
        JsonNode rental = draft("2026-09-01", "2026-09-03");
        UUID id = UUID.fromString(rental.get("id").asText());
        String url = rentalUrl(rental);
        jdbc.update("update rentals set status = 'OVERDUE' where id = ?", id);
        jdbc.update("update rental_items set status = 'OVERDUE' where rental_id = ?", id);
        create(url + "/items/" + rental.get("items").get(0).get("id").asText() + "/extensions", extension(newEnd, "10"));
        boolean current = newEnd.equals("2026-10-03");
        mvc.perform(get(url)).andExpect(jsonPath("$.items[0].status").value(current ? "ACTIVE" : "OVERDUE"))
                .andExpect(jsonPath("$.status").value(current ? "ACTIVE" : "OVERDUE"));
        var result = mvc.perform(post(rentalUrl(draft("2026-10-04", "2026-10-05")) + "/confirm"));
        if (current) result.andExpect(status().isOk()); else result.andExpect(status().isConflict());
    }

    @Test
    void extendingOneMachineDoesNotClearAnotherMachinesOverdueState() throws Exception {
        UUID second = UUID.fromString(create("/api/v1/equipment", Map.of("name", "Mezcladora", "description", "Prueba")).get("id").asText());
        var items = List.of(machine, second).stream().map(id -> Map.of("equipmentId", id, "pricingType", "FIXED",
                "unitPrice", 100, "quantity", 1, "startDate", "2026-09-01", "expectedReturnDate", "2026-09-03")).toList();
        JsonNode rental = create("/api/v1/rentals", Map.of("clientId", client, "items", items));
        UUID id = UUID.fromString(rental.get("id").asText());
        String url = rentalUrl(rental);
        jdbc.update("update rentals set status = 'OVERDUE' where id = ?", id);
        jdbc.update("update rental_items set status = 'OVERDUE' where rental_id = ?", id);
        create(url + "/items/" + rental.get("items").get(0).get("id").asText() + "/extensions", extension("2026-12-05", "10"));
        mvc.perform(get(url)).andExpect(jsonPath("$.status").value("OVERDUE"))
                .andExpect(jsonPath("$.items[1].status").value("OVERDUE"))
                .andExpect(jsonPath("$.items[1].expectedReturnDate").value("2026-09-03"));
        create(url + "/items/" + rental.get("items").get(1).get("id").asText() + "/extensions", extension("2026-12-07", "10"));
        mvc.perform(get(url)).andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.grandTotal").value(220));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class TimeConfig {
        @Bean @Primary Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-10-04T00:30:00Z"), ZoneOffset.UTC);
        }
    }

    @Test
    void nestedEndpointsValidateOwnershipAndMissingResources() throws Exception {
        JsonNode first = draft("2026-12-01", "2026-12-03");
        JsonNode second = draft("2026-12-05", "2026-12-07");
        String firstUrl = rentalUrl(first);
        String secondUrl = rentalUrl(second);
        JsonNode paid = create(firstUrl + "/payments", payment("30", "CASH"));
        mvc.perform(post(secondUrl + "/payments/" + paid.get("id").asText() + "/void").with(admin()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Error\"}")).andExpect(status().isNotFound());
        String wrongItem = secondUrl + "/items/" + first.get("items").get(0).get("id").asText() + "/extensions";
        mvc.perform(get(wrongItem)).andExpect(status().isNotFound());
        mvc.perform(post(wrongItem).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(extension("2026-12-10", "10"))))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/rentals/" + UUID.randomUUID() + "/payments")).andExpect(status().isNotFound());
    }

    @Test
    void concurrentPaymentsCannotExceedTheBalance() throws Exception {
        UUID id = UUID.fromString(draft("2026-12-01", "2026-12-03").get("id").asText());
        PaymentRequest owner = paymentRequest("60");
        PaymentRequest waiter = paymentRequest("60");
        blockedRace(() -> payments.create(id, owner), () -> payments.create(id, waiter), true);
        mvc.perform(get("/api/v1/rentals/" + id)).andExpect(jsonPath("$.totalPaid").value(60))
                .andExpect(jsonPath("$.payments.length()").value(1));
    }

    @Test
    void concurrentRetryOnlyCreatesOnePayment() throws Exception {
        UUID id = UUID.fromString(draft("2026-12-01", "2026-12-03").get("id").asText());
        PaymentRequest request = paymentRequest("60");
        blockedRace(() -> payments.create(id, request), () -> payments.create(id, request), false);
        assertThat(jdbc.queryForObject("select count(*) from payments", Integer.class)).isEqualTo(1);
    }

    @Test
    void concurrentExtensionsKeepAChainOfPreviousDates() throws Exception {
        JsonNode rental = draft("2026-12-01", "2026-12-03");
        UUID id = UUID.fromString(rental.get("id").asText());
        UUID item = UUID.fromString(rental.get("items").get(0).get("id").asText());
        rentals.confirm(id);
        blockedRace(() -> extensions.create(id, item, extensionRequest("2026-12-05")),
                () -> extensions.create(id, item, extensionRequest("2026-12-07")), false);
        mvc.perform(get(rentalUrl(rental))).andExpect(jsonPath("$.extensionTotal").value(20))
                .andExpect(jsonPath("$.items[0].extensions[1].previousReturnDate").value("2026-12-05"));
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void extensionAndReservationSerializeUsingEquipmentLocks(boolean extensionFirst) throws Exception {
        JsonNode rental = draft("2026-12-01", "2026-12-03");
        UUID id = UUID.fromString(rental.get("id").asText());
        UUID item = UUID.fromString(rental.get("items").get(0).get("id").asText());
        rentals.confirm(id);
        UUID other = UUID.fromString(draft("2026-12-05", "2026-12-07").get("id").asText());
        Runnable extend = () -> extensions.create(id, item, extensionRequest("2026-12-05"));
        Runnable reserve = () -> rentals.confirm(other);
        blockedRace(extensionFirst ? extend : reserve, extensionFirst ? reserve : extend, true);
        mvc.perform(get(rentalUrl(rental))).andExpect(jsonPath("$.items[0].expectedReturnDate").value(extensionFirst ? "2026-12-05" : "2026-12-03"))
                .andExpect(jsonPath("$.extensionTotal").value(extensionFirst ? 10 : 0));
    }

    PaymentRequest paymentRequest(String amount) {
        return new PaymentRequest(UUID.randomUUID(), new BigDecimal(amount), PaymentMethod.CASH, null, LocalDate.parse("2026-10-03"), null);
    }
    RentalExtensionRequest extensionRequest(String end) {
        return new RentalExtensionRequest(UUID.randomUUID(), LocalDate.parse(end), new BigDecimal("10"), "Trabajo pendiente");
    }
    void blockedRace(Runnable ownerAction, Runnable waiterAction, boolean conflict) throws Exception {
        CountDownLatch held = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        AtomicInteger waiterPid = new AtomicInteger();
        ExecutorService workers = Executors.newFixedThreadPool(2);
        try {
            Future<?> owner = workers.submit(() -> new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
                ownerAction.run(); held.countDown(); await(release);
            }));
            assertThat(held.await(10, TimeUnit.SECONDS)).isTrue();
            Future<?> waiter = workers.submit(() -> new TransactionTemplate(transactionManager).executeWithoutResult(tx -> {
                waiterPid.set(jdbc.queryForObject("select pg_backend_pid()", Integer.class)); waiterAction.run();
            }));
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
            boolean blocked = false;
            while (System.nanoTime() < deadline && !waiter.isDone()) {
                blocked = Boolean.TRUE.equals(jdbc.queryForObject("select exists(select 1 from pg_stat_activity where pid = ? and wait_event_type = 'Lock' and cardinality(pg_blocking_pids(pid)) > 0)", Boolean.class, waiterPid.get()));
                if (blocked) break;
                Thread.sleep(20);
            }
            assertThat(blocked).as("writer waits for a real PostgreSQL lock").isTrue();
            release.countDown(); owner.get(10, TimeUnit.SECONDS);
            if (conflict) assertThatThrownBy(() -> waiter.get(10, TimeUnit.SECONDS)).isInstanceOf(ExecutionException.class).hasCauseInstanceOf(ConflictException.class);
            else waiter.get(10, TimeUnit.SECONDS);
        } finally { release.countDown(); workers.shutdownNow(); assertThat(workers.awaitTermination(10, TimeUnit.SECONDS)).isTrue(); }
    }
    static void await(CountDownLatch latch) {
        try { if (!latch.await(15, TimeUnit.SECONDS)) throw new AssertionError("Transaction timed out"); }
        catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new AssertionError(e); }
    }
    JsonNode read(String url) throws Exception {
        return json.readTree(mvc.perform(get(url)).andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    }

    Map<String, Object> payment(String amount, String method) {
        return new HashMap<>(Map.of("requestId", UUID.randomUUID(), "amount", amount, "paymentMethod", method,
                "paymentDate", "2026-10-03", "reference", " Recibo 001 ", "notes", " Prueba "));
    }
    Map<String, Object> extension(String end, String price) {
        return new HashMap<>(Map.of("requestId", UUID.randomUUID(), "newReturnDate", end,
                "additionalPrice", price, "reason", " Trabajo pendiente "));
    }
    JsonNode draft(String start, String end) throws Exception {
        return create("/api/v1/rentals", Map.of("clientId", client, "items", List.of(Map.of(
                "equipmentId", machine, "pricingType", "FIXED", "unitPrice", 100, "quantity", 1,
                "startDate", start, "expectedReturnDate", end))));
    }
    String rentalUrl(JsonNode rental) { return "/api/v1/rentals/" + rental.get("id").asText(); }
    JsonNode create(String url, Object body) throws Exception {
        return json.readTree(mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    /** Voiding payments needs the superadmin's PAYMENTS_VOID permission. */
    private static org.springframework.test.web.servlet.request.RequestPostProcessor admin() {
        return admin("admin");
    }

    private static org.springframework.test.web.servlet.request.RequestPostProcessor admin(String name) {
        return user(name).authorities(com.inncosa.rentals.auth.security.AuthenticatedUser.authoritiesFor(
                com.inncosa.rentals.users.domain.UserRole.SUPERADMIN,
                java.util.EnumSet.allOf(com.inncosa.rentals.users.domain.Permission.class)));
    }
}
