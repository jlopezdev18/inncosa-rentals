package com.inncosa.rentals.notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.inncosa.rentals.auth.security.SessionCookies;
import com.inncosa.rentals.notifications.push.PushGateway;
import com.inncosa.rentals.notifications.push.PushMessage;
import com.inncosa.rentals.notifications.push.WebPushCrypto;
import com.inncosa.rentals.notifications.service.RentalReminderJob;
import com.inncosa.rentals.shared.test.AbstractPostgresIntegrationTest;
import com.inncosa.rentals.users.domain.AppUser;
import com.inncosa.rentals.users.domain.Permission;
import com.inncosa.rentals.users.domain.UserRole;
import com.inncosa.rentals.users.repository.AppUserRepository;
import jakarta.servlet.http.Cookie;
import java.security.KeyPair;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "app.push.reminders-cron=-")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PushNotificationsIntegrationTest.TestBeans.class)
class PushNotificationsIntegrationTest extends AbstractPostgresIntegrationTest {
    private static final String PASSWORD = "clave-segura-1";
    private static final KeyPair VAPID = WebPushCrypto.generateKeyPair();
    private static final String VAPID_PUBLIC = WebPushCrypto.base64Url(WebPushCrypto.rawPublicKey((ECPublicKey) VAPID.getPublic()));
    /** 09:00 in Tegucigalpa, so today is 2026-12-24. */
    private static final Instant NOW = Instant.parse("2026-12-24T15:00:00Z");

    @DynamicPropertySource
    static void push(DynamicPropertyRegistry registry) {
        registry.add("app.push.vapid-public-key", () -> VAPID_PUBLIC);
        registry.add("app.push.vapid-private-key",
                () -> WebPushCrypto.base64Url(WebPushCrypto.rawPrivateKey((ECPrivateKey) VAPID.getPrivate())));
        registry.add("app.push.subject", () -> "mailto:admin@example.com");
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired AppUserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired RecordingGateway gateway;
    @Autowired RentalReminderJob reminders;
    private final ObjectMapper json = new ObjectMapper();

    @BeforeEach
    void clean() {
        // TRUNCATE is confined to this suite's disposable Testcontainers database.
        jdbc.execute("truncate table audit_logs, clients, equipment, rentals, rental_items, rental_reminders_sent, "
                + "push_subscriptions, user_sessions, password_reset_tokens, users cascade");
        gateway.sent.clear();
    }

    @Test
    void configNeedsALoginAndGivesThePublicKey() throws Exception {
        mvc.perform(get("/api/v1/notifications/push/config")).andExpect(status().isUnauthorized());
        Cookie limited = login(user("Luis", "99990003", UserRole.USER, Set.of(Permission.CLIENTS_VIEW)));
        mvc.perform(get("/api/v1/notifications/push/config").cookie(limited)).andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.publicKey").value(VAPID_PUBLIC));
    }

    @Test
    void onlyKnownPushServicesAndValidKeysAreAccepted() throws Exception {
        Cookie session = login(admin("Ana", "99990001"));
        subscribe(session, subscription("http://fcm.googleapis.com/fcm/send/a")).andExpect(status().isBadRequest());
        subscribe(session, subscription("https://evil.example/fcm.googleapis.com")).andExpect(status().isBadRequest());
        subscribe(session, subscription("https://fcm.googleapis.com.evil.example/x")).andExpect(status().isBadRequest());
        subscribe(session, subscription("https://user@fcm.googleapis.com/x")).andExpect(status().isBadRequest());
        Map<String, Object> badKey = subscription("https://fcm.googleapis.com/fcm/send/a");
        badKey.put("keys", Map.of("p256dh", "BAAA", "auth", "BTBZMqHH6r4Tts7J_aSIgg"));
        subscribe(session, badKey).andExpect(status().isBadRequest());
        assertThat(count()).isZero();

        subscribe(session, subscription("https://fcm.googleapis.com/fcm/send/a")).andExpect(status().isNoContent());
        subscribe(session, subscription("https://updates.push.services.mozilla.com/wpush/v2/b")).andExpect(status().isNoContent());
        subscribe(session, subscription("https://web.push.apple.com/c")).andExpect(status().isNoContent());
        subscribe(session, subscription("https://wns2-par02p.notify.windows.com/w/?token=d")).andExpect(status().isNoContent());
        assertThat(count()).isEqualTo(4);
    }

    @Test
    void aSharedBrowserMovesToWhoeverSubscribedLastAndEachUserOnlyRemovesTheirOwn() throws Exception {
        AppUser ana = admin("Ana", "99990001");
        AppUser beto = user("Beto", "99990002", UserRole.USER, Set.of(Permission.RENTALS_VIEW));
        Cookie anaSession = login(ana);
        Cookie betoSession = login(beto);
        String endpoint = "https://fcm.googleapis.com/fcm/send/shared";

        subscribe(anaSession, subscription(endpoint)).andExpect(status().isNoContent());
        subscribe(betoSession, subscription(endpoint)).andExpect(status().isNoContent());
        assertThat(owner(endpoint)).isEqualTo(beto.getId());

        unsubscribe(anaSession, endpoint);
        assertThat(count()).isEqualTo(1);
        unsubscribe(betoSession, endpoint);
        assertThat(count()).isZero();
    }

    @Test
    void testNotificationGoesToTheUsersOwnBrowsersAndDropsGoneOnes() throws Exception {
        Cookie ana = login(admin("Ana", "99990001"));
        Cookie beto = login(user("Beto", "99990002", UserRole.USER, Set.of(Permission.RENTALS_VIEW)));
        mvc.perform(post("/api/v1/notifications/push/test").cookie(ana)).andExpect(status().isConflict());

        subscribe(ana, subscription("https://fcm.googleapis.com/fcm/send/ana-phone")).andExpect(status().isNoContent());
        subscribe(ana, subscription("https://fcm.googleapis.com/fcm/send/gone-laptop")).andExpect(status().isNoContent());
        subscribe(beto, subscription("https://fcm.googleapis.com/fcm/send/beto-phone")).andExpect(status().isNoContent());

        mvc.perform(post("/api/v1/notifications/push/test").cookie(ana)).andExpect(status().isOk())
                .andExpect(jsonPath("$.delivered").value(1));
        assertThat(gateway.endpoints()).containsExactlyInAnyOrder(
                "https://fcm.googleapis.com/fcm/send/ana-phone", "https://fcm.googleapis.com/fcm/send/gone-laptop");
        assertThat(gateway.sent.getFirst().message().title()).isEqualTo("Notificaciones activadas");
        assertThat(count()).isEqualTo(2);
    }

    @Test
    void returnRemindersGoOutOncePerRentalToTheStaffWhoCanOpenIt() throws Exception {
        AppUser ana = admin("Ana", "99990001");
        Cookie anaSession = login(ana);
        Cookie betoSession = login(user("Beto", "99990002", UserRole.USER, Set.of(Permission.RENTALS_CREATE)));
        Cookie luisSession = login(user("Luis", "99990003", UserRole.USER, Set.of(Permission.CLIENTS_VIEW)));
        subscribe(anaSession, subscription("https://fcm.googleapis.com/fcm/send/ana")).andExpect(status().isNoContent());
        subscribe(betoSession, subscription("https://fcm.googleapis.com/fcm/send/beto")).andExpect(status().isNoContent());
        subscribe(luisSession, subscription("https://fcm.googleapis.com/fcm/send/luis")).andExpect(status().isNoContent());

        UUID client = id(create(anaSession, "/api/v1/clients", Map.of("name", "Constructora Díaz",
                "identityNumber", "0801", "phone", "9999-1234")));
        UUID today = confirmed(anaSession, client, item(anaSession, "Taladro", "2026-12-20", "2026-12-24"),
                item(anaSession, "Mezcladora", "2026-12-20", "2026-12-24"));
        UUID tomorrow = confirmed(anaSession, client, item(anaSession, "Andamio", "2026-12-22", "2026-12-25"));
        UUID overdue = confirmed(anaSession, client, item(anaSession, "Compactadora", "2026-12-18", "2026-12-23"));
        confirmed(anaSession, client, item(anaSession, "Cortadora", "2026-12-01", "2026-12-14"));
        confirmed(anaSession, client, item(anaSession, "Generador", "2026-12-25", "2026-12-26"));
        create(anaSession, "/api/v1/rentals", Map.of("clientId", client,
                "items", List.of(item(anaSession, "Bomba", "2026-12-20", "2026-12-24"))));

        assertThat(reminders.run()).isEqualTo(3);

        assertThat(gateway.endpoints()).doesNotContain("https://fcm.googleapis.com/fcm/send/luis");
        assertThat(gateway.sent).hasSize(6);
        assertThat(gateway.messagesTo("https://fcm.googleapis.com/fcm/send/beto")).containsExactlyInAnyOrder(
                new PushMessage("Devolución hoy", "Constructora Díaz · " + codes(today), "/rentals/" + today,
                        "rental-" + today + "-due"),
                new PushMessage("Devolución mañana", "Constructora Díaz · " + codes(tomorrow), "/rentals/" + tomorrow,
                        "rental-" + tomorrow + "-due"),
                new PushMessage("Devolución vencida", "Constructora Díaz · " + codes(overdue)
                        + ". Debía volver el 23/12: confirma si volvió o registra una extensión.", "/rentals/" + overdue,
                        "rental-" + overdue + "-overdue"));
        assertThat(codes(today)).contains(", ").doesNotContain("Taladro");
        assertThat(codes(tomorrow)).endsWith(" Andamio");

        gateway.sent.clear();
        assertThat(reminders.run()).isZero();
        assertThat(gateway.sent).isEmpty();
    }

    @Test
    void anExtensionIsAnnouncedToTheOtherStaffButNotToWhoRegisteredIt() throws Exception {
        Cookie anaSession = login(admin("Ana", "99990001"));
        Cookie betoSession = login(user("Beto", "99990002", UserRole.USER, Set.of(Permission.RENTALS_VIEW)));
        subscribe(anaSession, subscription("https://fcm.googleapis.com/fcm/send/ana")).andExpect(status().isNoContent());
        subscribe(betoSession, subscription("https://fcm.googleapis.com/fcm/send/beto")).andExpect(status().isNoContent());
        UUID client = id(create(anaSession, "/api/v1/clients", Map.of("name", "Constructora Díaz",
                "identityNumber", "0801", "phone", "9999-1234")));
        UUID rental = confirmed(anaSession, client, item(anaSession, "Taladro", "2026-12-20", "2026-12-26"));
        JsonNode detail = json.readTree(mvc.perform(get("/api/v1/rentals/" + rental).cookie(anaSession))
                .andReturn().getResponse().getContentAsString());
        String itemId = detail.get("items").get(0).get("id").asText();

        create(anaSession, "/api/v1/rentals/" + rental + "/items/" + itemId + "/extensions", Map.of(
                "requestId", UUID.randomUUID(), "newReturnDate", "2026-12-30", "additionalPrice", "50", "reason", "Más trabajo"));

        long deadline = System.currentTimeMillis() + 5_000;
        while (gateway.sent.isEmpty() && System.currentTimeMillis() < deadline) Thread.sleep(25);
        Thread.sleep(100);
        assertThat(gateway.endpoints()).containsExactly("https://fcm.googleapis.com/fcm/send/beto");
        PushMessage message = gateway.sent.getFirst().message();
        assertThat(message.title()).isEqualTo("Renta extendida");
        assertThat(message.body()).isEqualTo("Constructora Díaz · " + codes(rental)
                + " ahora vuelve el 30/12. Registrada por Ana.");
        assertThat(message.url()).isEqualTo("/rentals/" + rental);
    }

    // --- helpers

    private AppUser admin(String name, String phone) {
        return user(name, phone, UserRole.ADMIN, EnumSet.noneOf(Permission.class));
    }

    private AppUser user(String name, String phone, UserRole role, Set<Permission> permissions) {
        String email = role == UserRole.USER ? null : name.toLowerCase() + "@example.com";
        AppUser user = AppUser.create(name, phone, email, role, permissions, encoder.encode(PASSWORD), NOW, "test");
        user.changePassword(encoder.encode(PASSWORD), NOW);
        return users.save(user);
    }

    private Cookie login(AppUser user) throws Exception {
        var result = mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("phone", user.getPhone(), "password", PASSWORD))))
                .andExpect(status().isOk()).andReturn();
        Cookie cookie = result.getResponse().getCookie(SessionCookies.NAME);
        return new Cookie(cookie.getName(), cookie.getValue());
    }

    private static Map<String, Object> subscription(String endpoint) {
        KeyPair browser = WebPushCrypto.generateKeyPair();
        Map<String, Object> body = new HashMap<>();
        body.put("endpoint", endpoint);
        body.put("keys", Map.of("p256dh", WebPushCrypto.base64Url(WebPushCrypto.rawPublicKey((ECPublicKey) browser.getPublic())),
                "auth", "BTBZMqHH6r4Tts7J_aSIgg"));
        return body;
    }

    private org.springframework.test.web.servlet.ResultActions subscribe(Cookie session, Map<String, Object> body) throws Exception {
        return mvc.perform(put("/api/v1/notifications/push/subscription").cookie(session)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    private void unsubscribe(Cookie session, String endpoint) throws Exception {
        mvc.perform(delete("/api/v1/notifications/push/subscription").cookie(session)
                .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("endpoint", endpoint))))
                .andExpect(status().isNoContent());
    }

    private int count() {
        return jdbc.queryForObject("select count(*) from push_subscriptions", Integer.class);
    }

    private UUID owner(String endpoint) {
        return jdbc.queryForObject("select user_id from push_subscriptions where endpoint = ?", UUID.class, endpoint);
    }

    private Map<String, Object> item(Cookie session, String machine, String start, String end) throws Exception {
        UUID equipment = id(create(session, "/api/v1/equipment", Map.of("name", machine, "description", "Prueba")));
        return Map.of("equipmentId", equipment, "pricingType", "FIXED", "unitPrice", 100, "quantity", 1,
                "startDate", start, "expectedReturnDate", end);
    }

    @SafeVarargs
    private UUID confirmed(Cookie session, UUID client, Map<String, Object>... items) throws Exception {
        UUID rental = id(create(session, "/api/v1/rentals", Map.of("clientId", client, "items", List.of(items))));
        mvc.perform(post("/api/v1/rentals/" + rental + "/confirm").cookie(session)).andExpect(status().isOk());
        return rental;
    }

    /** "EQ-1 Taladro" for one machine, "EQ-1, EQ-2" for several, in the rental's order. */
    private String codes(UUID rental) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                select e.code, e.name from rental_items i join equipment e on e.id = i.equipment_id
                where i.rental_id = ? order by i.item_position""", rental);
        if (rows.size() == 1) return rows.getFirst().get("code") + " " + rows.getFirst().get("name");
        return String.join(", ", rows.stream().map(row -> (String) row.get("code")).toList());
    }

    private JsonNode create(Cookie session, String url, Object body) throws Exception {
        return json.readTree(mvc.perform(post(url).cookie(session).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body))).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString());
    }

    private static UUID id(JsonNode node) { return UUID.fromString(node.get("id").asText()); }

    record Sent(String endpoint, PushMessage message) { }

    /** Records what would go to the push services; endpoints containing "gone" answer 410. */
    static class RecordingGateway implements PushGateway {
        final List<Sent> sent = new CopyOnWriteArrayList<>();

        @Override
        public Outcome send(Target target, PushMessage message) {
            sent.add(new Sent(target.endpoint(), message));
            return target.endpoint().contains("gone") ? Outcome.GONE : Outcome.DELIVERED;
        }

        List<String> endpoints() { return sent.stream().map(Sent::endpoint).toList(); }

        List<PushMessage> messagesTo(String endpoint) {
            return sent.stream().filter(s -> s.endpoint().equals(endpoint)).map(Sent::message).toList();
        }
    }

    @TestConfiguration
    static class TestBeans {
        @Bean @Primary RecordingGateway recordingGateway() { return new RecordingGateway(); }

        @Bean @Primary Clock fixedClock() { return Clock.fixed(NOW, ZoneOffset.UTC); }
    }
}
