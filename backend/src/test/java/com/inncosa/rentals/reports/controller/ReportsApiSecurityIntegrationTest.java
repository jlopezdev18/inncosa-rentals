package com.inncosa.rentals.reports.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.security.public-reports-api=false")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class ReportsApiSecurityIntegrationTest extends AbstractPostgresIntegrationTest {
    @Autowired MockMvc mvc;

    @Test
    void everyReportRequiresLoginWhenPublicAccessIsDisabled() throws Exception {
        mvc.perform(get("/api/v1/reports/equipment?category=AVAILABLE")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/reports/rentals-by-client?clientId=" + UUID.randomUUID())).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/reports/received-payments?from=2026-10-01&to=2026-10-03")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/reports/pending-balances")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/reports/income?from=2026-10-01&to=2026-10-03")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/reports/equipment")).andExpect(status().isUnauthorized());
        mvc.perform(put("/api/v1/reports/income")).andExpect(status().isUnauthorized());
        mvc.perform(delete("/api/v1/reports/pending-balances")).andExpect(status().isUnauthorized());
    }
}
