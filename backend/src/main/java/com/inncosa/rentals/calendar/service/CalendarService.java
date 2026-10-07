package com.inncosa.rentals.calendar.service;

import static com.inncosa.rentals.calendar.dto.CalendarDtos.*;

import com.inncosa.rentals.calendar.repository.CalendarRepository;
import com.inncosa.rentals.calendar.repository.CalendarRepository.RentalRow;
import com.inncosa.rentals.rentals.domain.RentalStatus;
import com.inncosa.rentals.shared.error.BadRequestException;
import com.inncosa.rentals.shared.error.ResourceNotFoundException;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class CalendarService {
    private final CalendarRepository repository;
    private final Clock clock;
    private final ZoneId zone;
    public CalendarService(CalendarRepository repository, Clock clock,
            @Value("${app.time-zone:America/Tegucigalpa}") String zone) {
        this.repository = repository;
        this.clock = clock;
        this.zone = ZoneId.of(zone);
    }

    public Response calendar(LocalDate from, LocalDate to, UUID equipmentId, Set<EventType> types, RentalStatus status) {
        if (from == null || to == null || from.isAfter(to) || ChronoUnit.DAYS.between(from, to) >= 366
                || from.getYear() < 1 || to.getYear() > 9998) {
            throw new BadRequestException("Selecciona un rango válido de hasta 366 días");
        }
        if (status == RentalStatus.DRAFT || status == RentalStatus.CANCELLED) {
            throw new BadRequestException("Estado de calendario inválido");
        }
        if (equipmentId != null && !repository.equipmentExists(equipmentId)) {
            throw new ResourceNotFoundException("La máquina no existe");
        }
        LocalDate today = LocalDate.now(clock.withZone(zone));
        Set<EventType> selected = types == null ? EnumSet.allOf(EventType.class) : types;
        List<Event> events = new ArrayList<>();
        if (selected.stream().anyMatch(t -> t != EventType.MAINTENANCE && t != EventType.EXTENSION)) {
            for (RentalRow item : repository.rentals(from, to, today, equipmentId)) {
                if (status != null && item.status() != status) continue;
                boolean open = item.status() == RentalStatus.OVERDUE && item.actual() == null;
                add(events, event(EventType.RENTAL, item, item.start(), open ? null :
                        item.actual() == null ? item.expected() : item.actual(), today, null, null, null, null), selected, from, to);
                add(events, event(EventType.DELIVERY, item, item.start(), item.start(), today, null, null, null, null), selected, from, to);
                if (item.actual() == null && item.status() != RentalStatus.RETURNED) {
                    add(events, event(EventType.EXPECTED_RETURN, item, item.expected(), item.expected(), today,
                            null, null, null, null), selected, from, to);
                }
                if (item.actual() != null) {
                    add(events, event(EventType.RETURN, item, item.actual(), item.actual(), today,
                            null, null, null, null), selected, from, to);
                }
            }
        }
        if (selected.contains(EventType.EXTENSION)) {
            for (var extension : repository.extensions(from, to, today, equipmentId)) {
                if (status != null && extension.item().status() != status) continue;
                add(events, event(EventType.EXTENSION, extension.item(), extension.previous().plusDays(1), extension.next(),
                        today, extension.id(), extension.previous(), extension.next(), extension.reason()), selected, from, to);
            }
        }
        if (status == null && selected.contains(EventType.MAINTENANCE)) {
            for (var period : repository.maintenance(from, to, equipmentId)) {
                events.add(new Event("MAINTENANCE:" + period.id(), EventType.MAINTENANCE, "Mantenimiento · " + period.code(),
                        period.start(), period.end(), period.equipmentId(), period.code(), period.name(), null, null,
                        null, null, null, period.id(), null, 0, false, null, null, null, null, period.reason()));
            }
        }
        events.sort(Comparator.comparing(Event::startDate).thenComparing(Event::equipmentCode).thenComparing(Event::id));
        return new Response(from, to, today, zone.getId(), List.copyOf(events));
    }

    private static Event event(EventType type, RentalRow item, LocalDate start, LocalDate end, LocalDate today,
            UUID extensionId, LocalDate previous, LocalDate next, String reason) {
        boolean overdue = item.status() == RentalStatus.OVERDUE && item.actual() == null;
        long days = overdue ? Math.max(0, ChronoUnit.DAYS.between(item.expected(), today)) : 0;
        String label = switch (type) {
            case RENTAL -> "Renta"; case DELIVERY -> "Entrega prevista";
            case EXPECTED_RETURN -> "Devolución esperada"; case RETURN -> "Devolución registrada";
            case EXTENSION -> "Extensión"; case MAINTENANCE -> "Mantenimiento";
        };
        return new Event(type + ":" + (extensionId == null ? item.id() : extensionId), type,
                label + " · " + item.equipmentCode(), start, end, item.equipmentId(), item.equipmentCode(),
                item.equipmentName(), item.rentalId(), item.id(), item.clientId(), item.clientName(), extensionId,
                null, item.status(), days, end == null, item.expected(), item.actual(), previous, next, reason);
    }

    private static void add(List<Event> events, Event event, Set<EventType> types, LocalDate from, LocalDate to) {
        if (types.contains(event.type()) && !event.startDate().isAfter(to)
                && (event.endDate() == null || !event.endDate().isBefore(from))) events.add(event);
    }
}
