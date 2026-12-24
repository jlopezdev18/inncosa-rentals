package com.inncosa.rentals.calendar.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.security.public-calendar-api=false")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CalendarApiSecurityIntegrationTest extends AbstractPostgresIntegrationTest {
    @Autowired MockMvc mvc;
    @Test void calendarRequiresLoginWhenPublicAccessIsDisabled() throws Exception {
        mvc.perform(get("/api/v1/calendar?from=2026-10-01&to=2026-10-02")).andExpect(status().isUnauthorized());
    }
}
