package com.inncosa.rentals.photos;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "app.security.public-photos-api=false",
        "app.security.public-equipment-api=true",
        "app.security.public-rentals-api=true"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PhotosApiSecurityIntegrationTest extends AbstractPostgresIntegrationTest {
    @Autowired MockMvc mvc;

    @Test
    void photoRulesCannotBeBypassedThroughPublicParentRoutes() throws Exception {
        UUID id = UUID.randomUUID();
        String equipment = "/api/v1/equipment/" + id + "/photos";
        String item = "/api/v1/rentals/" + id + "/items/" + id + "/photos";
        mvc.perform(get(equipment)).andExpect(status().isUnauthorized());
        mvc.perform(get(item)).andExpect(status().isUnauthorized());
        mvc.perform(post(equipment + "/uploads").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post(item + "/uploads").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/photos/{id}/confirm", id)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/photos/{id}/read-url", id)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/equipment")).andExpect(status().isOk());
        mvc.perform(get("/api/v1/rentals")).andExpect(status().isOk());
    }
}
