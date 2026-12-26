package com.inncosa.rentals.notifications.service;

import com.inncosa.rentals.notifications.config.PushSettings;
import com.inncosa.rentals.notifications.push.PushMessage;
import com.inncosa.rentals.notifications.repository.RentalReminderRepository;
import com.inncosa.rentals.notifications.repository.RentalReminderRepository.Reminder;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Tells the rental staff about machines due back today or tomorrow, and those whose return date
 * passed. Runs every hour of the working day so a restart does not skip a day; each reminder still
 * goes out once (see RentalReminderRepository). One notification per rental groups its machines.
 */
@Component
public class RentalReminderJob {
    private static final Logger log = LoggerFactory.getLogger(RentalReminderJob.class);
    static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM");

    private final RentalReminderRepository reminders;
    private final PushNotifier notifier;
    private final PushSettings settings;
    private final Clock clock;
    private final ZoneId zone;

    public RentalReminderJob(RentalReminderRepository reminders, PushNotifier notifier, PushSettings settings, Clock clock,
            @Value("${app.time-zone:America/Tegucigalpa}") String zone) {
        this.reminders = reminders;
        this.notifier = notifier;
        this.settings = settings;
        this.clock = clock;
        this.zone = ZoneId.of(zone);
    }

    @Scheduled(cron = "${app.push.reminders-cron:0 0 7-20 * * *}", zone = "${app.time-zone:America/Tegucigalpa}")
    public void scheduled() {
        try {
            run();
        } catch (RuntimeException exception) {
            log.error("Rental reminders failed", exception);
        }
    }

    /** @return how many notifications were sent (one per rental and kind) */
    public int run() {
        if (!settings.enabled()) return 0;
        LocalDate today = LocalDate.now(clock.withZone(zone));
        LocalDate overdueFrom = today.minusDays(Math.max(1, settings.properties().overdueLookback().toDays()));
        List<Reminder> claimed = reminders.claim(today, overdueFrom, clock.instant());

        Map<String, List<Reminder>> byRental = new LinkedHashMap<>();
        for (Reminder reminder : claimed) {
            byRental.computeIfAbsent(reminder.kind() + "|" + reminder.rentalId() + "|" + reminder.returnDate(),
                    key -> new ArrayList<>()).add(reminder);
        }
        byRental.values().forEach(group -> notifier.sendToRentalStaff(message(group), null));
        return byRental.size();
    }

    static PushMessage message(List<Reminder> group) {
        Reminder first = group.getFirst();
        UUID rentalId = first.rentalId();
        String machines = group.size() == 1
                ? first.equipmentCode() + " " + first.equipmentName()
                : String.join(", ", group.stream().map(Reminder::equipmentCode).toList());
        String who = first.clientName() + " · " + machines;
        String url = "/rentals/" + rentalId;
        return switch (first.kind()) {
            case DUE_TODAY -> new PushMessage("Devolución hoy", who, url, "rental-" + rentalId + "-due");
            case DUE_TOMORROW -> new PushMessage("Devolución mañana", who, url, "rental-" + rentalId + "-due");
            case OVERDUE -> new PushMessage("Devolución vencida",
                    who + ". Debía volver el " + DAY.format(first.returnDate()) + ": confirma si volvió o registra una extensión.",
                    url, "rental-" + rentalId + "-overdue");
        };
    }
}
