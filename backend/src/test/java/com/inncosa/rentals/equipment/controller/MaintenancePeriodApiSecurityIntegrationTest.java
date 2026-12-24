package com.inncosa.rentals.equipment.controller;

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

@SpringBootTest(properties = "app.security.public-equipment-api=false")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class MaintenancePeriodApiSecurityIntegrationTest extends AbstractPostgresIntegrationTest {
    @Autowired MockMvc mvc;

    @Test
    void allMaintenanceOperationsRequireLoginWhenPublicEquipmentAccessIsDisabled() throws Exception {
        String url = "/api/v1/equipment/" + UUID.randomUUID() + "/maintenance-periods";
        String detail = url + "/" + UUID.randomUUID();
        mvc.perform(get(url)).andExpect(status().isUnauthorized());
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(put(detail).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(delete(detail)).andExpect(status().isUnauthorized());
    }
}
