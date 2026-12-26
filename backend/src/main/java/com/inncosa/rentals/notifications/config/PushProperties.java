package com.inncosa.rentals.notifications.config;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Web Push settings. Push stays off while the VAPID keys are empty; generate a pair with
 * {@code com.inncosa.rentals.notifications.push.Vapid} (see docs/local-development.md).
 *
 * @param vapidPublicKey          base64url of the public key; browsers subscribe with it
 * @param vapidPrivateKey         base64url of the private key; a secret
 * @param subject                 mailto: or https: contact sent to the push services
 * @param allowedHosts            push services a subscription may point to; any subdomain of each is accepted
 * @param ttl                     how long a push service keeps a message for a device that is offline
 * @param maxSubscriptionsPerUser browsers kept per user; the oldest is dropped beyond it
 * @param overdueLookback         how far back a missed return date still triggers its notification
 */
@ConfigurationProperties("app.push")
public record PushProperties(
        String vapidPublicKey,
        String vapidPrivateKey,
        String subject,
        @DefaultValue({"fcm.googleapis.com", "push.services.mozilla.com", "push.apple.com", "notify.windows.com"})
        List<String> allowedHosts,
        @DefaultValue("24h") Duration ttl,
        @DefaultValue("10") int maxSubscriptionsPerUser,
        @DefaultValue("3d") Duration overdueLookback) {

    boolean keysConfigured() {
        return present(vapidPublicKey) && present(vapidPrivateKey);
    }

    boolean keysPartlyConfigured() {
        return present(vapidPublicKey) != present(vapidPrivateKey);
    }

    private static boolean present(String value) {
        return value != null && !value.isBlank();
    }
}
