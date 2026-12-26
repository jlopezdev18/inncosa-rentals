package com.inncosa.rentals.notifications.service;

import com.inncosa.rentals.auth.security.AuthenticatedUser;
import com.inncosa.rentals.notifications.config.PushSettings;
import com.inncosa.rentals.notifications.push.PushMessage;
import com.inncosa.rentals.rentals.domain.RentalExtendedEvent;
import jakarta.annotation.PreDestroy;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Tells the rest of the rental staff that a rental was extended. Sending waits on the push services,
 * so it runs off the request thread: the extension is already saved and its response is not delayed.
 */
@Component
public class RentalExtensionNotifications {
    private static final Logger log = LoggerFactory.getLogger(RentalExtensionNotifications.class);

    private final PushNotifier notifier;
    private final PushSettings settings;
    private final ExecutorService sender = Executors.newVirtualThreadPerTaskExecutor();

    public RentalExtensionNotifications(PushNotifier notifier, PushSettings settings) {
        this.notifier = notifier;
        this.settings = settings;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onExtended(RentalExtendedEvent event) {
        if (!settings.enabled()) return;
        // Read here, on the request thread, where the signed-in user is still known.
        UUID actor = currentUserId();
        PushMessage message = message(event);
        sender.execute(() -> {
            try {
                notifier.sendToRentalStaff(message, actor);
            } catch (RuntimeException exception) {
                log.error("Could not send the extension notification for rental {}", event.rentalId(), exception);
            }
        });
    }

    static PushMessage message(RentalExtendedEvent event) {
        String body = event.clientName() + " · " + event.equipmentCode() + " " + event.equipmentName()
                + " ahora vuelve el " + RentalReminderJob.DAY.format(event.newReturnDate()) + ". Registrada por "
                + event.actorName() + ".";
        return new PushMessage("Renta extendida", body, "/rentals/" + event.rentalId(),
                "rental-" + event.rentalId() + "-extension-" + event.extensionId());
    }

    private static UUID currentUserId() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user ? user.id() : null;
    }

    @PreDestroy
    void stop() { sender.shutdown(); }
}
