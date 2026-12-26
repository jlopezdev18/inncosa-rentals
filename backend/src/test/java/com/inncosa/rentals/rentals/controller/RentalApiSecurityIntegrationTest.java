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
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import com.inncosa.rentals.auth.security.AuthenticatedUser;
import com.inncosa.rentals.users.domain.Permission;
import com.inncosa.rentals.users.domain.UserRole;
import java.util.EnumSet;
import java.util.Set;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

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
        mvc.perform(post("/api/v1/rentals/{id}/cancel", id).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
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

    @Test
    void cancellingNeedsItsOwnPermission() throws Exception {
        String url = "/api/v1/rentals/" + UUID.randomUUID() + "/cancel";
        String body = "{\"reason\":\"Motivo\"}";
        // Editing rentals is not enough.
        mvc.perform(post(url).with(as(UserRole.USER, EnumSet.of(Permission.RENTALS_VIEW, Permission.RENTALS_EDIT)))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isForbidden());
        // Past the permission check, the made-up rental is not found.
        mvc.perform(post(url).with(as(UserRole.USER, EnumSet.of(Permission.RENTALS_CANCEL)))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isNotFound());
        mvc.perform(post(url).with(as(UserRole.ADMIN, Set.of()))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isNotFound());
    }

    private static RequestPostProcessor as(UserRole role, Set<Permission> granted) {
        return user("tester").authorities(AuthenticatedUser.authoritiesFor(role, role.effectivePermissions(granted)));
    }
}
