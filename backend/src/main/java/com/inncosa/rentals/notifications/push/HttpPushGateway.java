package com.inncosa.rentals.notifications.push;

import com.inncosa.rentals.notifications.config.PushSettings;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Sends over HTTPS to the push service named in the subscription's endpoint (Google, Mozilla, Apple, Microsoft). */
@Component
public class HttpPushGateway implements PushGateway {
    private static final Logger log = LoggerFactory.getLogger(HttpPushGateway.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final PushSettings settings;
    private final Clock clock;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    public HttpPushGateway(PushSettings settings, Clock clock) {
        this.settings = settings;
        this.clock = clock;
    }

    @Override
    public Outcome send(Target target, PushMessage message) {
        Vapid vapid = settings.vapid().orElseThrow(() -> new IllegalStateException("Push is not configured"));
        URI endpoint = URI.create(target.endpoint());
        byte[] body = WebPushCrypto.encrypt(message.toJson().getBytes(StandardCharsets.UTF_8),
                WebPushCrypto.fromBase64Url(target.p256dh()), WebPushCrypto.fromBase64Url(target.authSecret()));
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(TIMEOUT)
                .header("Authorization", vapid.authorization(endpoint, clock.instant()))
                .header("Content-Encoding", "aes128gcm")
                .header("Content-Type", "application/octet-stream")
                .header("TTL", Long.toString(settings.properties().ttl().toSeconds()))
                .header("Urgency", "normal")
                .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                .build();
        try {
            int status = http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status >= 200 && status < 300) return Outcome.DELIVERED;
            if (status == 404 || status == 410) return Outcome.GONE;
            // The endpoint path identifies the device, so only the host goes to the log.
            log.warn("Push service {} answered {}", endpoint.getHost(), status);
            return Outcome.FAILED;
        } catch (IOException exception) {
            log.warn("Could not reach push service {}: {}", endpoint.getHost(), exception.toString());
            return Outcome.FAILED;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return Outcome.FAILED;
        }
    }
}
