package com.inncosa.rentals.notifications.service;

import com.inncosa.rentals.notifications.config.PushSettings;
import com.inncosa.rentals.notifications.domain.PushSubscription;
import com.inncosa.rentals.notifications.push.PushGateway;
import com.inncosa.rentals.notifications.push.PushMessage;
import com.inncosa.rentals.notifications.repository.PushSubscriptionRepository;
import com.inncosa.rentals.users.domain.AppUser;
import com.inncosa.rentals.users.domain.Permission;
import com.inncosa.rentals.users.repository.AppUserRepository;
import java.time.Clock;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Sends to every browser of the chosen users. No transaction is held while the push services answer;
 * each browser is tried once, and one that the push service reports gone is deleted.
 */
@Service
public class PushNotifier {
    /** The permissions that open a rental, which is where rental notifications lead. Mirrors SecurityConfig. */
    static final Set<Permission> RENTALS_READ = EnumSet.of(Permission.RENTALS_VIEW, Permission.RENTALS_CREATE,
            Permission.RENTALS_EDIT, Permission.PAYMENTS_REGISTER);

    private final PushSubscriptionRepository subscriptions;
    private final AppUserRepository users;
    private final PushGateway gateway;
    private final PushSettings settings;
    private final Clock clock;

    public PushNotifier(PushSubscriptionRepository subscriptions, AppUserRepository users, PushGateway gateway,
            PushSettings settings, Clock clock) {
        this.subscriptions = subscriptions;
        this.users = users;
        this.gateway = gateway;
        this.settings = settings;
        this.clock = clock;
    }

    /** @return how many browsers accepted the message */
    public int sendToUser(UUID userId, PushMessage message) {
        return deliver(subscriptions.findAllByUserIdOrderByCreatedAtDesc(userId), message);
    }

    /**
     * To the active users who can open rentals.
     *
     * @param exceptUserId who caused the event, who does not need to hear about it; may be null
     */
    public int sendToRentalStaff(PushMessage message, UUID exceptUserId) {
        if (!settings.enabled()) return 0;
        List<UUID> recipients = users.findAll().stream()
                .filter(AppUser::isActive)
                .filter(user -> !user.isMustChangePassword())
                .filter(user -> !Collections.disjoint(user.getEffectivePermissions(), RENTALS_READ))
                .map(AppUser::getId)
                .filter(id -> !id.equals(exceptUserId))
                .toList();
        if (recipients.isEmpty()) return 0;
        return deliver(subscriptions.findAllByUserIdIn(recipients), message);
    }

    private int deliver(List<PushSubscription> targets, PushMessage message) {
        if (!settings.enabled()) return 0;
        int delivered = 0;
        for (PushSubscription subscription : targets) {
            switch (gateway.send(subscription.target(), message)) {
                case DELIVERED -> {
                    delivered++;
                    subscriptions.markDelivered(subscription.getId(), clock.instant());
                }
                case GONE -> subscriptions.deleteGone(subscription.getId());
                case FAILED -> { }
            }
        }
        return delivered;
    }
}
