package com.inncosa.rentals.rentals.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import java.util.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = "app.security.public-rentals-api=true")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RentalCancellationIntegrationTest extends AbstractPostgresIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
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
    void cancellingAReservationFreesTheDatesAndKeepsItsPayments() throws Exception {
        String url = rentalUrl(draft("2026-12-01", "2026-12-03"));
        mvc.perform(post(url + "/confirm")).andExpect(status().isOk());
        create(url + "/payments", payment("30"));

        cancel(url, " El cliente desistió ").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.items[0].status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancellationReason").value("El cliente desistió"))
                .andExpect(jsonPath("$.cancelledAt").isNotEmpty())
                .andExpect(jsonPath("$.cancelledBy").isNotEmpty())
                .andExpect(jsonPath("$.payments[0].status").value("RECORDED"))
                .andExpect(jsonPath("$.totalPaid").value(30));

        // The same machine and dates can be reserved again.
        String other = rentalUrl(draft("2026-12-02", "2026-12-04"));
        mvc.perform(post(other + "/confirm")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("RESERVED"));

        assertThat(jdbc.queryForObject("select count(*) from audit_logs where action = 'CANCEL' and entity_type = 'RENTAL'",
                Integer.class)).isEqualTo(1);
    }

    @Test
    void repeatingTheCancellationIsIdempotentButAnotherReasonIsRejected() throws Exception {
        String url = rentalUrl(draft("2026-12-01", "2026-12-03"));
        cancel(url, "Duplicada").andExpect(status().isOk());
        cancel(url, " Duplicada ").andExpect(status().isOk()).andExpect(jsonPath("$.cancellationReason").value("Duplicada"));
        cancel(url, "Otro motivo").andExpect(status().isConflict());
        assertThat(jdbc.queryForObject("select count(*) from audit_logs where action = 'CANCEL'", Integer.class)).isEqualTo(1);
    }

    @Test
    void aCancelledRentalAcceptsNoPaymentsEditsOrConfirmation() throws Exception {
        JsonNode rental = draft("2026-12-01", "2026-12-03");
        String url = rentalUrl(rental);
        cancel(url, "Error de captura").andExpect(status().isOk());
        mvc.perform(post(url + "/payments").contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(payment("10"))))
                .andExpect(status().isConflict());
        mvc.perform(post(url + "/confirm")).andExpect(status().isConflict());
        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("clientId", client,
                "items", List.of(item("2026-12-01", "2026-12-03")))))).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(strings = { "ACTIVE", "OVERDUE", "RETURNED" })
    void aRentalThatHasGoneOutCannotBeCancelled(String state) throws Exception {
        JsonNode rental = draft("2026-12-01", "2026-12-03");
        UUID id = UUID.fromString(rental.get("id").asText());
        jdbc.update("update rentals set status = ? where id = ?", state, id);
        jdbc.update("update rental_items set status = ? where rental_id = ?", state, id);
        cancel(rentalUrl(rental), "Tarde").andExpect(status().isConflict());
        mvc.perform(get(rentalUrl(rental))).andExpect(jsonPath("$.status").value(state))
                .andExpect(jsonPath("$.cancellationReason").doesNotExist());
    }

    @Test
    void aReasonIsRequiredAndTheRentalMustExist() throws Exception {
        String url = rentalUrl(draft("2026-12-01", "2026-12-03"));
        cancel(url, "   ").andExpect(status().isBadRequest());
        mvc.perform(post(url + "/cancel").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
        cancel(url, "x".repeat(2001)).andExpect(status().isBadRequest());
        cancel("/api/v1/rentals/" + UUID.randomUUID(), "Motivo").andExpect(status().isNotFound());
        mvc.perform(get(url)).andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void theNewPermissionCanBeStored() {
        assertThat(jdbc.queryForObject("select pg_get_constraintdef(oid) from pg_constraint where conname = 'user_permissions_permission_check'",
                String.class)).contains("RENTALS_CANCEL");
    }

    ResultActions cancel(String url, String reason) throws Exception {
        return mvc.perform(post(url + "/cancel").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("reason", reason))));
    }
    Map<String, Object> payment(String amount) {
        return new HashMap<>(Map.of("requestId", UUID.randomUUID(), "amount", amount, "paymentMethod", "CASH",
                "paymentDate", "2026-10-03", "reference", "Recibo", "notes", "Prueba"));
    }
    Map<String, Object> item(String start, String end) {
        return Map.of("equipmentId", machine, "pricingType", "FIXED", "unitPrice", 100, "quantity", 1,
                "startDate", start, "expectedReturnDate", end);
    }
    JsonNode draft(String start, String end) throws Exception {
        return create("/api/v1/rentals", Map.of("clientId", client, "items", List.of(item(start, end))));
    }
    String rentalUrl(JsonNode rental) { return "/api/v1/rentals/" + rental.get("id").asText(); }
    JsonNode create(String url, Object body) throws Exception {
        return json.readTree(mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }
}
