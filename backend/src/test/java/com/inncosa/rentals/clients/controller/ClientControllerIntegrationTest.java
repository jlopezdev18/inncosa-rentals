package com.inncosa.rentals.clients.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
@Transactional
class ClientControllerIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @PersistenceContext
    private EntityManager entityManager;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void createPersistsNormalizedFieldsAndOptionalRtn() throws Exception {
        Map<String, String> request = validRequest();
        request.put("name", "  Ana Rivera  ");
        request.put("rtn", "  08011990000123  ");
        request.put("email", "  ana@example.com  ");
        request.put("notes", "  Cliente frecuente  ");
        String id = createClient(request);

        mockMvc.perform(get("/api/v1/clients/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ana Rivera"))
                .andExpect(jsonPath("$.identityNumber").value("0801199000001"))
                .andExpect(jsonPath("$.phone").value("9999-0000"))
                .andExpect(jsonPath("$.address").value("Barrio El Centro"))
                .andExpect(jsonPath("$.rtn").value("08011990000123"))
                .andExpect(jsonPath("$.email").value("ana@example.com"))
                .andExpect(jsonPath("$.notes").value("Cliente frecuente"))
                .andExpect(jsonPath("$.createdAt").exists())
                .andExpect(jsonPath("$.updatedAt").exists())
                .andExpect(jsonPath("$.createdBy").value("system"));
    }

    @Test
    void optionalFieldsCanBeOmittedAndClearedOnUpdate() throws Exception {
        Map<String, String> request = validRequest();
        String id = createClient(request);
        mockMvc.perform(get("/api/v1/clients/{id}", id))
                .andExpect(jsonPath("$.rtn").isEmpty())
                .andExpect(jsonPath("$.email").isEmpty())
                .andExpect(jsonPath("$.notes").isEmpty());
        request.put("rtn", "08011990000123");
        request.put("email", "ana@example.com");
        request.put("notes", "Notas originales");
        updateClient(id, request);
        String original = mockMvc.perform(get("/api/v1/clients/{id}", id))
                .andReturn().getResponse().getContentAsString();
        request.put("name", "Ana actualizada");
        request.put("identityNumber", "0801199100002");
        request.put("phone", "8888-0000");
        request.put("address", "Nueva dirección");
        request.put("rtn", "   ");
        request.put("email", "   ");
        request.put("notes", "   ");
        updateClient(id, request);

        mockMvc.perform(get("/api/v1/clients/{id}", id))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Ana actualizada"))
                .andExpect(jsonPath("$.identityNumber").value("0801199100002"))
                .andExpect(jsonPath("$.phone").value("8888-0000"))
                .andExpect(jsonPath("$.address").value("Nueva dirección"))
                .andExpect(jsonPath("$.rtn").isEmpty())
                .andExpect(jsonPath("$.email").isEmpty())
                .andExpect(jsonPath("$.notes").isEmpty())
                .andExpect(jsonPath("$.createdAt").value(objectMapper.readTree(original).get("createdAt").asText()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"name", "identityNumber", "phone"})
    void rejectsMissingNullAndBlankRequiredFieldsOnCreateAndUpdate(String field) throws Exception {
        String id = createClient(validRequest());
        for (int variant = 0; variant < 4; variant++) {
            Map<String, String> request = validRequest();
            switch (variant) {
                case 0 -> request.remove(field);
                case 1 -> request.put(field, null);
                case 2 -> request.put(field, "");
                default -> request.put(field, "   ");
            }
            assertInvalidCreateAndUpdate(id, request, field);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"missing", "null", "empty", "blank"})
    void allowsOptionalAddressOnCreateAndUpdate(String variant) throws Exception {
        Map<String, String> request = validRequest();
        switch (variant) {
            case "missing" -> request.remove("address");
            case "null" -> request.put("address", null);
            case "empty" -> request.put("address", "");
            default -> request.put("address", "   ");
        }
        String id = createClient(request);
        mockMvc.perform(get("/api/v1/clients/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.address").isEmpty());

        updateClient(id, validRequest());
        mockMvc.perform(get("/api/v1/clients/{id}", id))
                .andExpect(jsonPath("$.address").value("Barrio El Centro"));

        updateClient(id, request);
        mockMvc.perform(get("/api/v1/clients/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ana Rivera"))
                .andExpect(jsonPath("$.address").isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"name,120", "identityNumber,30", "address,500", "rtn,30", "email,254", "notes,2000"})
    void validatesLengthsOnCreateAndUpdate(String field, int maximum) throws Exception {
        String id = createClient(validRequest());
        Map<String, String> request = validRequest();
        request.put(field, "X".repeat(maximum + 1));
        assertInvalidCreateAndUpdate(id, request, field);
        request.put(field, field.equals("email") ? "a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(63) + "." + "d".repeat(61) : "X".repeat(maximum));
        createClient(request);
        updateClient(id, request);
    }

    @ParameterizedTest
    @ValueSource(strings = {"99990000", "9999-0000", "9999 0000", "+504 9999-0000", "(504) 9999-0000", "50499990000"})
    void storesEveryAcceptedPhoneFormatAsEightDigits(String phone) throws Exception {
        Map<String, String> request = validRequest();
        request.put("phone", phone);
        String id = createClient(request);
        mockMvc.perform(get("/api/v1/clients/{id}", id)).andExpect(jsonPath("$.phone").value("9999-0000"));
        assertThat(entityManager.createNativeQuery("select phone from clients where id = cast(:id as uuid)")
                .setParameter("id", id).getSingleResult()).isEqualTo("99990000");
    }

    @ParameterizedTest
    @ValueSource(strings = {"9999", "9999-000", "9999-00000", "999900001", "+1 555 999 0000", "abcd-efgh", "5049999000"})
    void rejectsPhonesThatAreNotEightDigits(String phone) throws Exception {
        String id = createClient(validRequest());
        Map<String, String> request = validRequest();
        request.put("phone", phone);
        assertInvalidCreateAndUpdate(id, request, "phone");
    }

    @Test
    void rejectsInvalidEmailWithoutChangingClient() throws Exception {
        String id = createClient(validRequest());
        Map<String, String> request = validRequest();
        request.put("email", "invalid-email");
        assertInvalidCreateAndUpdate(id, request, "email");
    }

    @Test
    void searchesByNameIdentityPhoneAndRtnIgnoringCaseAndOuterWhitespace() throws Exception {
        String anaId = createClient(validRequest());
        Map<String, String> other = new HashMap<>(Map.of(
                "name", "Zulema Torres", "identityNumber", "0501198500002",
                "phone", "2222-3333", "address", "Barrio La Granja", "rtn", "05011985000029"));
        String otherId = createClient(other);
        for (String query : new String[] {" ANA ", "08011990", "9999-0000", "99990000"}) {
            mockMvc.perform(get("/api/v1/clients").param("search", query))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(anaId));
        }
        mockMvc.perform(get("/api/v1/clients").param("search", "000029"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(otherId));
        mockMvc.perform(get("/api/v1/clients"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(anaId));
        mockMvc.perform(get("/api/v1/clients").param("search", "   "))
                .andExpect(jsonPath("$.length()").value(2));
        mockMvc.perform(get("/api/v1/clients").param("search", "sin coincidencias"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void searchTreatsSqlWildcardsAsLiteralText() throws Exception {
        createClient(validRequest());
        Map<String, String> special = validRequest();
        special.put("name", "Cliente %_! especial");
        String id = createClient(special);
        for (String query : new String[] {"%", "_", "%_", "!", "%_!"}) {
            mockMvc.perform(get("/api/v1/clients").param("search", query))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(1))
                    .andExpect(jsonPath("$[0].id").value(id));
        }
    }

    @Test
    void unknownClientReturnsNotFoundForReadAndUpdate() throws Exception {
        UUID unknownId = UUID.randomUUID();
        mockMvc.perform(get("/api/v1/clients/{id}", unknownId)).andExpect(status().isNotFound());
        mockMvc.perform(put("/api/v1/clients/{id}", unknownId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validRequest())))
                .andExpect(status().isNotFound());
    }

    private void assertInvalidCreateAndUpdate(String id, Map<String, String> request, String field) throws Exception {
        String body = objectMapper.writeValueAsString(request);
        mockMvc.perform(post("/api/v1/clients").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", startsWith(field + ":")));
        mockMvc.perform(put("/api/v1/clients/{id}", id).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", startsWith(field + ":")));
        mockMvc.perform(get("/api/v1/clients/{id}", id))
                .andExpect(jsonPath("$.name").value("Ana Rivera"));
        String list = mockMvc.perform(get("/api/v1/clients")).andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(list).size()).isEqualTo(1);
    }

    private String createClient(Map<String, String> request) throws Exception {
        String body = mockMvc.perform(post("/api/v1/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/v1/clients/")))
                .andReturn().getResponse().getContentAsString();
        entityManager.flush();
        entityManager.clear();
        return objectMapper.readTree(body).get("id").asText();
    }

    private void updateClient(String id, Map<String, String> request) throws Exception {
        mockMvc.perform(put("/api/v1/clients/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
        entityManager.flush();
        entityManager.clear();
    }

    private Map<String, String> validRequest() {
        return new HashMap<>(Map.of("name", "Ana Rivera", "identityNumber", "0801199000001",
                "phone", "+504 9999-0000", "address", "Barrio El Centro"));
    }
}
