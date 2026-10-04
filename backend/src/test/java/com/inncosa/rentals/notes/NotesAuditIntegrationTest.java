package com.inncosa.rentals.notes;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class NotesAuditIntegrationTest extends AbstractPostgresIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    final ObjectMapper json = new ObjectMapper();

    @Test
    void createsDatedEquipmentNote() throws Exception {
        var machine = create("/api/v1/equipment", Map.of("name", "Taladro", "description", "Equipo de prueba"));
        var note = create("/api/v1/equipment/" + machine.get("id").asText() + "/notes",
                Map.of("requestId", UUID.randomUUID(), "description", " Revisión preventiva ",
                        "eventDate", "2026-10-03", "noteType", "MAINTENANCE"));
        assertThat(note.get("description").asText()).isEqualTo("Revisión preventiva");
        assertThat(note.get("version").asLong()).isZero();
    }

    JsonNode create(String url, Object body) throws Exception {
        return json.readTree(mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body))).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString());
    }
}
