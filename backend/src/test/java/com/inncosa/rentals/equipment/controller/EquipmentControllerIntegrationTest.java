package com.inncosa.rentals.equipment.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inncosa.rentals.equipment.repository.EquipmentRepository;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EquipmentControllerIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();


    @Autowired
    private EquipmentRepository equipmentRepository;

    @BeforeEach
    void cleanDatabase() {
        equipmentRepository.deleteAll();
    }

    @Test
    void createEquipmentPersistsAndReturnsCreatedResponse() throws Exception {
        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Taladro",
                                  "description": "Taladro percutor",
                                  "brand": "Bosch",
                                  "model": "GSB",
                                  "year": 2025
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/v1/equipment/")))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.code", startsWith("EQ-")))
                .andExpect(jsonPath("$.name").value("Taladro"))
                .andExpect(jsonPath("$.description").value("Taladro percutor"))
                .andExpect(jsonPath("$.brand").value("Bosch"))
                .andExpect(jsonPath("$.model").value("GSB"))
                .andExpect(jsonPath("$.year").value(2025))
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.createdBy").value("system"))
                .andExpect(jsonPath("$.updatedBy").value("system"));
    }

    @Test
    void createEquipmentRejectsMissingRequiredFields() throws Exception {
        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "description": "Taladro percutor"
                                }
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Taladro"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createEquipmentRejectsInvalidYear() throws Exception {
        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Taladro",
                                  "description": "Taladro percutor",
                                  "year": 1899
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(startsWith("Equipment year must be between 1900")));
    }

    @ParameterizedTest
    @CsvSource({"name,120", "brand,120", "model,120", "mainPhotoKey,500"})
    void createEquipmentRejectsOversizedFieldsWithoutPersisting(String field, int maximumLength) throws Exception {
        Map<String, String> request = new HashMap<>(Map.of(
                "name", "Taladro",
                "description", "Taladro percutor"));
        request.put(field, "A".repeat(maximumLength + 1));

        mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        field + ": must not exceed " + maximumLength + " characters"));

        assertThat(equipmentRepository.count()).isZero();
    }

    @ParameterizedTest
    @CsvSource({"name,120", "brand,120", "model,120", "mainPhotoKey,500"})
    void updateEquipmentRejectsOversizedFieldsWithoutChangingEquipment(String field, int maximumLength) throws Exception {
        String id = createEquipment("Taladro", "Taladro percutor");
        Map<String, String> request = new HashMap<>(Map.of(
                "name", "Taladro editado",
                "description", "Descripcion editada"));
        request.put(field, "A".repeat(maximumLength + 1));

        mockMvc.perform(put("/api/v1/equipment/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        field + ": must not exceed " + maximumLength + " characters"));

        mockMvc.perform(get("/api/v1/equipment/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Taladro"))
                .andExpect(jsonPath("$.description").value("Taladro percutor"))
                .andExpect(jsonPath("$.brand").doesNotExist())
                .andExpect(jsonPath("$.model").doesNotExist())
                .andExpect(jsonPath("$.mainPhotoKey").doesNotExist());
        assertThat(equipmentRepository.count()).isEqualTo(1);
    }

    @Test
    void createEquipmentAcceptsFieldsAtMaximumLength() throws Exception {
        Map<String, String> request = maximumLengthRequest();
        MvcResult result = mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andReturn();
        String id = objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/equipment/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(request.get("name")))
                .andExpect(jsonPath("$.brand").value(request.get("brand")))
                .andExpect(jsonPath("$.model").value(request.get("model")))
                .andExpect(jsonPath("$.mainPhotoKey").doesNotExist());
    }

    @Test
    void updateEquipmentAcceptsFieldsAtMaximumLength() throws Exception {
        String id = createEquipment("Taladro", "Taladro percutor");
        Map<String, String> request = maximumLengthRequest();

        mockMvc.perform(put("/api/v1/equipment/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/equipment/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value(request.get("name")))
                .andExpect(jsonPath("$.brand").value(request.get("brand")))
                .andExpect(jsonPath("$.model").value(request.get("model")))
                .andExpect(jsonPath("$.mainPhotoKey").doesNotExist());
    }

    @Test
    void findAllAndFindByIdReturnPersistedEquipment() throws Exception {
        String firstId = createEquipment("Taladro", "Taladro percutor");
        String secondId = createEquipment("Mezcladora", "Mezcladora de concreto");

        mockMvc.perform(get("/api/v1/equipment"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(firstId))
                .andExpect(jsonPath("$[1].id").value(secondId));

        mockMvc.perform(get("/api/v1/equipment/{id}", firstId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(firstId))
                .andExpect(jsonPath("$.name").value("Taladro"));
    }

    @Test
    void updateEquipmentChangesEditableFieldsAndKeepsCode() throws Exception {
        String id = createEquipment("Taladro", "Taladro percutor");
        String originalCode = findEquipmentCode(id);

        mockMvc.perform(put("/api/v1/equipment/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Taladro industrial",
                                  "description": "Taladro actualizado",
                                  "brand": "Makita",
                                  "model": "HP",
                                  "year": 2024
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.code").value(originalCode))
                .andExpect(jsonPath("$.name").value("Taladro industrial"))
                .andExpect(jsonPath("$.description").value("Taladro actualizado"))
                .andExpect(jsonPath("$.brand").value("Makita"))
                .andExpect(jsonPath("$.model").value("HP"))
                .andExpect(jsonPath("$.year").value(2024))
                .andExpect(jsonPath("$.mainPhotoKey").doesNotExist());
    }

    @Test
    void updateStatusChangesEquipmentStatus() throws Exception {
        String id = createEquipment("Taladro", "Taladro percutor");

        mockMvc.perform(patch("/api/v1/equipment/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "MAINTENANCE"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("MAINTENANCE"))
                .andExpect(jsonPath("$.displayStatus").value("MAINTENANCE"));
    }

    @ParameterizedTest
    @CsvSource({"RESERVED", "RENTED"})
    void updateStatusRejectsStatesDerivedFromRentals(String derived) throws Exception {
        String id = createEquipment("Taladro", "Taladro percutor");

        mockMvc.perform(patch("/api/v1/equipment/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"%s\"}".formatted(derived)))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/v1/equipment/{id}", id))
                .andExpect(jsonPath("$.status").value("AVAILABLE"))
                .andExpect(jsonPath("$.displayStatus").value("AVAILABLE"))
                .andExpect(jsonPath("$.periods").isEmpty());
    }

    @Test
    void deleteMarksEquipmentInactive() throws Exception {
        String id = createEquipment("Taladro", "Taladro percutor");

        mockMvc.perform(delete("/api/v1/equipment/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));

        mockMvc.perform(get("/api/v1/equipment/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Taladro"))
                .andExpect(jsonPath("$.status").value("INACTIVE"));
        assertThat(equipmentRepository.count()).isEqualTo(1);
    }

    @Test
    void findByIdReturnsNotFoundForUnknownEquipment() throws Exception {
        mockMvc.perform(get("/api/v1/equipment/{id}", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    private Map<String, String> maximumLengthRequest() {
        return Map.of(
                "name", "N".repeat(120),
                "description", "Taladro percutor",
                "brand", "B".repeat(120),
                "model", "M".repeat(120));
    }

    private String createEquipment(String name, String description) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/equipment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "%s",
                                  "description": "%s"
                                }
                                """.formatted(name, description)))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("id").asText();
    }

    private String findEquipmentCode(String id) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/v1/equipment/{id}", id))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.get("code").asText();
    }
}
