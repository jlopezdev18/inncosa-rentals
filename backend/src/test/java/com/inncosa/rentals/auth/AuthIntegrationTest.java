package com.inncosa.rentals.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inncosa.rentals.auth.security.SessionCookies;
import com.inncosa.rentals.auth.service.PasswordResetMailer;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import com.inncosa.rentals.users.domain.AppUser;
import com.inncosa.rentals.users.domain.Permission;
import com.inncosa.rentals.users.domain.UserRole;
import com.inncosa.rentals.users.repository.AppUserRepository;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest(properties = {
        "app.security.public-equipment-api=false", "app.security.public-clients-api=false",
        "app.security.public-rentals-api=false", "app.security.public-audit-api=false",
        "app.security.public-reports-api=false", "app.security.public-calendar-api=false",
        "app.security.public-photos-api=false"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class AuthIntegrationTest extends AbstractPostgresIntegrationTest {
    private static final String PASSWORD = "clave-segura-1";

    @Autowired MockMvc mvc;
    @Autowired AppUserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired JdbcTemplate jdbc;
    @MockitoBean PasswordResetMailer mailer;
    private final ObjectMapper json = new ObjectMapper();

    @BeforeEach
    void cleanUsers() {
        jdbc.update("delete from user_sessions");
        jdbc.update("delete from password_reset_tokens");
        jdbc.update("delete from users");
    }

    @Test
    void loginAcceptsAnyPhoneFormatAndLogoutEndsTheSession() throws Exception {
        user("Ana Admin", "99990001", "ana@example.com", UserRole.ADMIN, PASSWORD, false);

        Cookie session = login("+504 9999-0001", PASSWORD);
        mvc.perform(get("/api/v1/auth/me").cookie(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ana Admin"))
                .andExpect(jsonPath("$.phone").value("9999-0001"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.mustChangePassword").value(false));

        MvcResult logout = mvc.perform(post("/api/v1/auth/logout").cookie(session))
                .andExpect(status().isNoContent()).andReturn();
        assertThat(logout.getResponse().getCookie(SessionCookies.NAME).getMaxAge()).isZero();
        mvc.perform(get("/api/v1/auth/me").cookie(session)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/clients").cookie(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousRequestsGetAJson401() throws Exception {
        mvc.perform(get("/api/v1/rentals")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Tu sesión terminó. Vuelve a iniciar sesión."));
        mvc.perform(get("/api/v1/auth/me").cookie(new Cookie(SessionCookies.NAME, "inventado")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordsLockTheAccountAfterFiveAttempts() throws Exception {
        user("Eva Empleada", "99990002", null, UserRole.USER, PASSWORD, false);
        String unknown = body(Map.of("phone", "9999-9998", "password", PASSWORD));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(unknown))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Celular o contraseña incorrectos."));

        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                    .content(body(Map.of("phone", "99990002", "password", "equivocada"))))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("phone", "99990002", "password", PASSWORD))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.startsWith("Demasiados intentos")));
    }

    @Test
    void temporaryPasswordOnlyAllowsChangingIt() throws Exception {
        user("Eva Empleada", "99990003", null, UserRole.USER, "temporal-123", true);
        Cookie session = login("99990003", "temporal-123");

        mvc.perform(get("/api/v1/auth/me").cookie(session)).andExpect(jsonPath("$.mustChangePassword").value(true));
        mvc.perform(get("/api/v1/clients").cookie(session)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Debes cambiar tu contraseña temporal antes de continuar."));

        changePassword(session, "temporal-123", "9999-0003").andExpect(status().isBadRequest());
        changePassword(session, "otra-cosa", "nueva-clave-1").andExpect(status().isBadRequest());
        changePassword(session, "temporal-123", "nueva-clave-1").andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(false));
        mvc.perform(get("/api/v1/clients").cookie(session)).andExpect(status().isOk());
    }

    @Test
    void changingThePasswordSignsOutOtherDevices() throws Exception {
        user("Ana Admin", "99990004", "ana@example.com", UserRole.ADMIN, PASSWORD, false);
        Cookie phone = login("99990004", PASSWORD);
        Cookie laptop = login("99990004", PASSWORD);

        changePassword(laptop, PASSWORD, "nueva-clave-2").andExpect(status().isOk());
        mvc.perform(get("/api/v1/auth/me").cookie(laptop)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/auth/me").cookie(phone)).andExpect(status().isUnauthorized());
    }

    @Test
    void usersCannotManageUsersOrVoidPayments() throws Exception {
        user("Eva Empleada", "99990005", null, UserRole.USER, PASSWORD, false);
        Cookie session = login("99990005", PASSWORD);

        mvc.perform(get("/api/v1/users").cookie(session)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("No tienes permiso para realizar esta operación."));
        mvc.perform(post("/api/v1/users").cookie(session).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/rentals/{id}/payments/{paymentId}/void", UUID.randomUUID(), UUID.randomUUID())
                .cookie(session).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/reports/pending-balances").cookie(session)).andExpect(status().isOk());
    }

    @Test
    void theLoggedInUserIsRecordedAsTheActor() throws Exception {
        user("Eva Empleada", "99990006", null, UserRole.USER, PASSWORD, false);
        Cookie session = login("99990006", PASSWORD);
        mvc.perform(post("/api/v1/clients").cookie(session).contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("name", "Cliente", "identityNumber", "0801199000001", "phone", "9999-1111"))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.createdBy").value("Eva Empleada"));
    }

    @Test
    void adminManagesUsersWithTemporaryPasswords() throws Exception {
        AppUser admin = user("Ana Admin", "99990007", "ana@example.com", UserRole.ADMIN, PASSWORD, false);
        Cookie adminSession = login("99990007", PASSWORD);

        JsonNode created = json.readTree(mvc.perform(post("/api/v1/users").cookie(adminSession)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("name", "Luis", "phone", "9999 0008", "role", "USER"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.phone").value("9999-0008"))
                .andExpect(jsonPath("$.user.mustChangePassword").value(true))
                .andReturn().getResponse().getContentAsString());
        String userId = created.get("user").get("id").asText();
        Cookie luis = login("99990008", created.get("temporaryPassword").asText());

        mvc.perform(post("/api/v1/users").cookie(adminSession).contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("name", "Otro", "phone", "99990008", "role", "USER"))))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/v1/users").cookie(adminSession).contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("name", "Jefe", "phone", "99990009", "email", "jefe@example.com", "role", "ADMIN"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Solo el superadministrador gestiona administradores."));
        mvc.perform(post("/api/v1/users").cookie(adminSession).contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("name", "Corto", "phone", "1234", "role", "USER"))))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/v1/users/{id}/deactivate", userId).cookie(adminSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));
        mvc.perform(get("/api/v1/auth/me").cookie(luis)).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("phone", "99990008", "password", created.get("temporaryPassword").asText()))))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/v1/users/{id}/activate", userId).cookie(adminSession)).andExpect(status().isOk());
        String reset = json.readTree(mvc.perform(post("/api/v1/users/{id}/reset-password", userId).cookie(adminSession))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString())
                .get("temporaryPassword").asText();
        login("99990008", reset);

        mvc.perform(post("/api/v1/users/{id}/deactivate", admin.getId()).cookie(adminSession))
                .andExpect(status().isBadRequest());
        mvc.perform(put("/api/v1/users/{id}", admin.getId()).cookie(adminSession).contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("name", "Ana", "phone", "99990007", "email", "ana@example.com", "role", "USER"))))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/users").cookie(adminSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void forgottenPasswordIsResetThroughTheEmailedLink() throws Exception {
        user("Ana Admin", "99990010", "ana@example.com", UserRole.ADMIN, PASSWORD, false);
        Cookie oldSession = login("99990010", PASSWORD);

        mvc.perform(post("/api/v1/auth/password-reset").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("phone", "9999-0010")))).andExpect(status().isAccepted());
        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(mailer).send(any(AppUser.class), link.capture(), anyLong());
        assertThat(link.getValue()).startsWith("http://localhost:3000/reset-password?token=");
        String token = link.getValue().substring(link.getValue().indexOf("token=") + 6);

        confirm(token, "corta").andExpect(status().isBadRequest());
        confirm(token, "recuperada-1").andExpect(status().isNoContent());
        confirm(token, "recuperada-2").andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/auth/me").cookie(oldSession)).andExpect(status().isUnauthorized());
        login("99990010", "recuperada-1");
    }

    @Test
    void resetRequestsRevealNothingAndSendNothingWithoutAnEmail() throws Exception {
        user("Eva Empleada", "99990011", null, UserRole.USER, PASSWORD, false);
        for (String phone : new String[] {"99990011", "99999999", "abc"}) {
            mvc.perform(post("/api/v1/auth/password-reset").contentType(MediaType.APPLICATION_JSON)
                    .content(body(Map.of("phone", phone)))).andExpect(status().isAccepted());
        }
        verify(mailer, never()).send(any(), any(), anyLong());
        mvc.perform(post("/api/v1/auth/password-reset/confirm").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("token", "inventado", "newPassword", "recuperada-1"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void aLimitedUserOnlyReachesWhatWasGranted() throws Exception {
        user("Carlos Mostrador", "99990020", null, UserRole.USER,
                EnumSet.of(Permission.CLIENTS_CREATE, Permission.RENTALS_CREATE, Permission.CALENDAR_VIEW), PASSWORD, false);
        Cookie session = login("99990020", PASSWORD);

        mvc.perform(get("/api/v1/auth/me").cookie(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.permissions").value(org.hamcrest.Matchers.containsInAnyOrder(
                        "CLIENTS_CREATE", "RENTALS_CREATE", "CALENDAR_VIEW")));
        // Creating a rental needs the client and machine lists, even without the view permissions.
        mvc.perform(get("/api/v1/clients").cookie(session)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/equipment").cookie(session)).andExpect(status().isOk());
        String client = json.readTree(mvc.perform(post("/api/v1/clients").cookie(session).contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("name", "Cliente", "identityNumber", "0801199000002", "phone", "9999-2222"))))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString()).get("id").asText();

        mvc.perform(put("/api/v1/clients/{id}", client).cookie(session).contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("name", "Otro", "identityNumber", "0801199000002", "phone", "9999-2222"))))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/equipment").cookie(session).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/reports/pending-balances").cookie(session)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/audit-logs").cookie(session)).andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/rentals/{id}/payments", UUID.randomUUID()).cookie(session)
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
    }

    @Test
    void changedPermissionsApplyOnTheNextRequestAndVoidingCannotBeGranted() throws Exception {
        user("Sara Super", "99990021", "sara@example.com", UserRole.SUPERADMIN, PASSWORD, false);
        AppUser worker = user("Carlos", "99990022", null, UserRole.USER, EnumSet.of(Permission.CALENDAR_VIEW), PASSWORD, false);
        Cookie superadmin = login("99990021", PASSWORD);
        Cookie session = login("99990022", PASSWORD);
        mvc.perform(get("/api/v1/reports/pending-balances").cookie(session)).andExpect(status().isForbidden());

        mvc.perform(put("/api/v1/users/{id}", worker.getId()).cookie(superadmin).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("name", "Carlos", "phone", "99990022", "role", "USER",
                        "permissions", List.of("REPORTS_VIEW", "PAYMENTS_VOID")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissions").value(org.hamcrest.Matchers.contains("REPORTS_VIEW")));

        mvc.perform(get("/api/v1/reports/pending-balances").cookie(session)).andExpect(status().isOk());
        mvc.perform(get("/api/v1/auth/me").cookie(session)).andExpect(status().isOk())
                .andExpect(jsonPath("$.permissions").value(org.hamcrest.Matchers.contains("REPORTS_VIEW")));
    }

    @Test
    void onlyTheSuperadminManagesAdminsAndVoidsPayments() throws Exception {
        AppUser superadmin = user("Sara Super", "99990023", "sara@example.com", UserRole.SUPERADMIN, PASSWORD, false);
        AppUser admin = user("Ana Admin", "99990024", "ana@example.com", UserRole.ADMIN, PASSWORD, false);
        Cookie superSession = login("99990023", PASSWORD);
        Cookie adminSession = login("99990024", PASSWORD);

        mvc.perform(get("/api/v1/auth/me").cookie(adminSession)).andExpect(status().isOk())
                .andExpect(jsonPath("$.permissions.length()").value(Permission.values().length - 1))
                .andExpect(jsonPath("$.permissions").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.hasItem("PAYMENTS_VOID"))));
        mvc.perform(post("/api/v1/users/{id}/reset-password", superadmin.getId()).cookie(adminSession))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/rentals/{id}/payments/{paymentId}/void", UUID.randomUUID(), UUID.randomUUID())
                .cookie(adminSession).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"x\"}"))
                .andExpect(status().isForbidden());

        // The admin manages users and their permissions.
        mvc.perform(post("/api/v1/users").cookie(adminSession).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("name", "Luis", "phone", "99990025", "role", "USER",
                        "permissions", List.of("CLIENTS_VIEW", "RENTALS_VIEW")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.permissions").value(org.hamcrest.Matchers.contains("CLIENTS_VIEW", "RENTALS_VIEW")));

        // The superadmin manages admins.
        mvc.perform(post("/api/v1/users/{id}/deactivate", admin.getId()).cookie(superSession)).andExpect(status().isOk());
        mvc.perform(post("/api/v1/users").cookie(superSession).contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("name", "Jefe", "phone", "99990026", "role", "ADMIN"))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/users").cookie(superSession).contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("name", "Jefe", "phone", "99990026", "email", "jefe@example.com", "role", "ADMIN"))))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.user.role").value("ADMIN"));
        mvc.perform(post("/api/v1/rentals/{id}/payments/{paymentId}/void", UUID.randomUUID(), UUID.randomUUID())
                .cookie(superSession).contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Error\"}"))
                .andExpect(result -> assertThat(result.getResponse().getStatus()).isNotIn(401, 403));
    }

    /** A USER gets every grantable permission, like the employees migrated from before permissions existed. */
    private AppUser user(String name, String phone, String email, UserRole role, String password, boolean temporary) {
        Set<Permission> all = EnumSet.allOf(Permission.class);
        return user(name, phone, email, role, all, password, temporary);
    }

    private AppUser user(String name, String phone, String email, UserRole role, Set<Permission> permissions,
            String password, boolean temporary) {
        AppUser user = AppUser.create(name, phone, email, role, permissions, encoder.encode(password), Instant.now(), "test");
        if (!temporary) user.changePassword(encoder.encode(password), Instant.now());
        return users.save(user);
    }

    private Cookie login(String phone, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("phone", phone, "password", password))))
                .andExpect(status().isOk()).andReturn();
        Cookie cookie = result.getResponse().getCookie(SessionCookies.NAME);
        assertThat(cookie).isNotNull();
        assertThat(cookie.isHttpOnly()).isTrue();
        assertThat(cookie.getPath()).isEqualTo("/api");
        return new Cookie(cookie.getName(), cookie.getValue());
    }

    private org.springframework.test.web.servlet.ResultActions changePassword(Cookie session, String current, String next)
            throws Exception {
        return mvc.perform(post("/api/v1/auth/password").cookie(session).contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("currentPassword", current, "newPassword", next))));
    }

    private org.springframework.test.web.servlet.ResultActions confirm(String token, String password) throws Exception {
        return mvc.perform(post("/api/v1/auth/password-reset/confirm").contentType(MediaType.APPLICATION_JSON)
                .content(body(Map.of("token", token, "newPassword", password))));
    }

    private String body(Map<String, String> values) throws Exception {
        return json.writeValueAsString(values);
    }
}
