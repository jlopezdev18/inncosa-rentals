package com.inncosa.rentals.notifications.config;

import com.inncosa.rentals.notifications.push.Vapid;
import java.util.Optional;

/** Whether push is on, and the server's VAPID identity when it is. */
public final class PushSettings {
    private final PushProperties properties;
    private final Vapid vapid;

    PushSettings(PushProperties properties, Vapid vapid) {
        this.properties = properties;
        this.vapid = vapid;
    }

    public boolean enabled() { return vapid != null; }

    public Optional<Vapid> vapid() { return Optional.ofNullable(vapid); }

    public PushProperties properties() { return properties; }
}
