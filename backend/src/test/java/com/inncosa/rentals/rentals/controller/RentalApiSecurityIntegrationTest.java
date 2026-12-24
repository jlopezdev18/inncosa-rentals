package com.inncosa.rentals.rentals.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.security.public-rentals-api=false")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class RentalApiSecurityIntegrationTest extends AbstractPostgresIntegrationTest {
    @Autowired MockMvc mvc;
    @Test
    void allRentalOperationsRequireLoginWhenPublicAccessIsDisabled() throws Exception {
        UUID id = UUID.randomUUID();
        mvc.perform(get("/api/v1/rentals")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/rentals/{id}", id)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/rentals").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(put("/api/v1/rentals/{id}", id).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/rentals/{id}/confirm", id)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/rentals/availability").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/rentals/{id}/payments", id)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/rentals/{id}/payments", id).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/rentals/{id}/payments/{paymentId}/void", id, UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON).content("{}")) .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/rentals/{id}/items/{itemId}/extensions", id, UUID.randomUUID())).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/rentals/{id}/items/{itemId}/extensions", id, UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON).content("{}")) .andExpect(status().isUnauthorized());
    }
}
