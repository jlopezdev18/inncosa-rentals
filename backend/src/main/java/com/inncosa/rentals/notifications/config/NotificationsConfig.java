package com.inncosa.rentals.notifications.config;

import com.inncosa.rentals.auth.config.AuthProperties;
import com.inncosa.rentals.notifications.push.Vapid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Runs the rental reminders on a schedule (see RentalReminderJob). */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(PushProperties.class)
public class NotificationsConfig {
    private static final Logger log = LoggerFactory.getLogger(NotificationsConfig.class);

    @Bean
    public PushSettings pushSettings(PushProperties properties, AuthProperties auth) {
        if (properties.keysPartlyConfigured()) {
            throw new IllegalStateException("Set both PUSH_VAPID_PUBLIC_KEY and PUSH_VAPID_PRIVATE_KEY, or neither");
        }
        if (!properties.keysConfigured()) {
            log.info("Push notifications are off: PUSH_VAPID_PUBLIC_KEY and PUSH_VAPID_PRIVATE_KEY are not set");
            return new PushSettings(properties, null);
        }
        String subject = properties.subject() == null || properties.subject().isBlank() ? auth.publicUrl() : properties.subject();
        return new PushSettings(properties, Vapid.of(properties.vapidPublicKey(), properties.vapidPrivateKey(), subject));
    }
}
