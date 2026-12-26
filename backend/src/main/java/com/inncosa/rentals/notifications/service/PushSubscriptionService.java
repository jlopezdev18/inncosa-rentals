package com.inncosa.rentals.notifications.service;

import com.inncosa.rentals.notifications.config.PushSettings;
import com.inncosa.rentals.notifications.domain.PushSubscription;
import com.inncosa.rentals.notifications.dto.PushDtos.PushConfigResponse;
import com.inncosa.rentals.notifications.dto.PushDtos.SubscriptionRequest;
import com.inncosa.rentals.notifications.push.PushMessage;
import com.inncosa.rentals.notifications.push.WebPushCrypto;
import com.inncosa.rentals.notifications.repository.PushSubscriptionRepository;
import com.inncosa.rentals.shared.error.BadRequestException;
import com.inncosa.rentals.shared.error.ConflictException;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PushSubscriptionService {
    private final PushSubscriptionRepository subscriptions;
    private final PushSettings settings;
    private final PushNotifier notifier;
    private final Clock clock;

    public PushSubscriptionService(PushSubscriptionRepository subscriptions, PushSettings settings, PushNotifier notifier,
            Clock clock) {
        this.subscriptions = subscriptions;
        this.settings = settings;
        this.notifier = notifier;
        this.clock = clock;
    }

    public PushConfigResponse config() {
        return new PushConfigResponse(settings.enabled(), settings.vapid().map(v -> v.publicKey()).orElse(null));
    }

    /** Saves this browser for the user, taking it over if another user had it (a shared device). */
    @Transactional
    public void subscribe(UUID userId, SubscriptionRequest request) {
        requireEnabled();
        String endpoint = validEndpoint(request.endpoint());
        String p256dh = request.keys().p256dh().strip();
        String auth = request.keys().auth().strip();
        validKeys(p256dh, auth);
        var now = clock.instant();
        subscriptions.findByEndpoint(endpoint).ifPresentOrElse(
                existing -> existing.renew(userId, p256dh, auth, now),
                () -> subscriptions.save(PushSubscription.create(userId, endpoint, p256dh, auth, now)));
        subscriptions.flush();
        List<PushSubscription> own = subscriptions.findAllByUserIdOrderByCreatedAtDesc(userId);
        int max = settings.properties().maxSubscriptionsPerUser();
        if (own.size() > max) subscriptions.deleteAll(own.subList(max, own.size()));
    }

    /** Removes the browser only if it is the user's; nothing happens otherwise. */
    public void unsubscribe(UUID userId, String endpoint) {
        subscriptions.deleteOwn(userId, endpoint.strip());
    }

    public int sendTest(UUID userId) {
        requireEnabled();
        if (subscriptions.findAllByUserIdOrderByCreatedAtDesc(userId).isEmpty()) {
            throw new ConflictException("Activa las notificaciones en este dispositivo antes de enviar una prueba");
        }
        return notifier.sendToUser(userId, new PushMessage("Notificaciones activadas",
                "Así se verán los avisos de devoluciones y extensiones.", "/notifications", "test"));
    }

    private void requireEnabled() {
        if (!settings.enabled()) {
            throw new ConflictException("Las notificaciones no están configuradas en el servidor");
        }
    }

    /** The backend posts to this address, so only the known push services are accepted. */
    private String validEndpoint(String raw) {
        String value = raw.strip();
        URI uri;
        try {
            uri = new URI(value);
        } catch (URISyntaxException exception) {
            throw invalidEndpoint();
        }
        String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
        boolean known = settings.properties().allowedHosts().stream()
                .map(allowed -> allowed.toLowerCase(Locale.ROOT))
                .anyMatch(allowed -> host.equals(allowed) || host.endsWith("." + allowed));
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getRawUserInfo() != null
                || (uri.getPort() != -1 && uri.getPort() != 443) || !known) {
            throw invalidEndpoint();
        }
        return value;
    }

    private static void validKeys(String p256dh, String auth) {
        try {
            WebPushCrypto.publicKey(WebPushCrypto.fromBase64Url(p256dh));
            if (WebPushCrypto.fromBase64Url(auth).length != 16) throw new IllegalArgumentException();
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Las llaves de la suscripción no son válidas");
        }
    }

    private static BadRequestException invalidEndpoint() {
        return new BadRequestException("La dirección de la suscripción no es de un servicio de notificaciones conocido");
    }
}
