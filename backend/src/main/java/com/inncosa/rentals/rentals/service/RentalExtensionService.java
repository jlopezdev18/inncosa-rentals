package com.inncosa.rentals.rentals.service;

import com.inncosa.rentals.availability.dto.AvailabilityWindow;
import com.inncosa.rentals.audit.domain.*;
import com.inncosa.rentals.audit.service.*;
import com.inncosa.rentals.availability.service.AvailabilityService;
import com.inncosa.rentals.equipment.domain.EquipmentStatus;
import com.inncosa.rentals.rentals.domain.*;
import com.inncosa.rentals.rentals.dto.*;
import com.inncosa.rentals.rentals.repository.RentalRepository;
import com.inncosa.rentals.shared.error.*;
import com.inncosa.rentals.shared.security.CurrentActor;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RentalExtensionService {
    private final RentalRepository rentals;
    private final AvailabilityService availability;
    private final Clock clock;
    private final ZoneId zone;
    private final AuditService audit;
    private final ApplicationEventPublisher events;

    public RentalExtensionService(RentalRepository rentals, AvailabilityService availability, Clock clock,
            @Value("${app.time-zone:America/Tegucigalpa}") String zone, AuditService audit,
            ApplicationEventPublisher events) {
        this.rentals = rentals;
        this.availability = availability;
        this.clock = clock;
        this.zone = ZoneId.of(zone);
        this.audit = audit;
        this.events = events;
    }
    @Transactional(readOnly = true)
    public List<RentalExtensionResponse> list(UUID rentalId, UUID itemId) {
        Rental rental = rentals.findById(rentalId).orElseThrow(() -> missing("La renta"));
        return item(rental, itemId).getExtensions().stream().map(RentalExtensionResponse::from).toList();
    }
    @Transactional
    public RentalExtensionResponse create(UUID rentalId, UUID itemId, RentalExtensionRequest request) {
        Rental rental = rentals.findForUpdate(rentalId).orElseThrow(() -> missing("La renta"));
        RentalItem item = item(rental, itemId);
        var existing = item.getExtensions().stream().filter(e -> e.getRequestId().equals(request.requestId())).findFirst();
        if (existing.isPresent()) {
            if (!existing.get().matches(request)) throw new ConflictException("La solicitud ya fue usada con otros datos de extensión");
            return RentalExtensionResponse.from(existing.get());
        }
        if (rental.getStatus() == RentalStatus.CANCELLED || rental.getStatus() == RentalStatus.RETURNED
                || rental.getStatus() == RentalStatus.DRAFT) throw new ConflictException("La renta no admite extensiones en su estado actual");
        item.requireExtendable();
        if (!request.newReturnDate().isAfter(item.getExpectedReturnDate())) {
            throw new BadRequestException("La nueva devolución debe ser posterior a la fecha vigente");
        }
        var machines = availability.requireAvailable(List.of(new AvailabilityWindow(item.getEquipment().getId(),
                item.getStartDate(), request.newReturnDate(), item.getId())), null);
        var machine = machines.get(item.getEquipment().getId());
        if (machine.getStatus() == EquipmentStatus.INACTIVE || machine.getStatus() == EquipmentStatus.MAINTENANCE) {
            throw new ConflictException("La máquina " + machine.getCode() + " está inactiva o en mantenimiento");
        }
        var now = clock.instant().truncatedTo(ChronoUnit.MICROS);
        String user = CurrentActor.name();
        RentalExtension extension = RentalExtension.create(item, request, now, user);
        var previous = BusinessAuditSnapshots.rental(rental);
        LocalDate today = LocalDate.now(clock.withZone(zone));
        item.addExtension(extension, today, now, user);
        rental.refreshOverdueStatus(today);
        rental.touch(now, user);
        audit.record(AuditAction.EXTEND, AuditEntityType.RENTAL_EXTENSION, extension.getId(), item.getEquipment().getId(), rentalId,
                new AuditSnapshot(), BusinessAuditSnapshots.extension(extension, item));
        audit.record(AuditAction.UPDATE, AuditEntityType.RENTAL, rentalId, item.getEquipment().getId(), rentalId,
                previous, BusinessAuditSnapshots.rental(rental));
        events.publishEvent(new RentalExtendedEvent(rentalId, extension.getId(), rental.getClient().getName(),
                machine.getCode(), machine.getName(), extension.getNewReturnDate(), user));
        return RentalExtensionResponse.from(extension);
    }
    private RentalItem item(Rental rental, UUID itemId) {
        return rental.getItems().stream().filter(i -> i.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> missing("La máquina de esta renta"));
    }
    private ResourceNotFoundException missing(String resource) { return new ResourceNotFoundException(resource + " no existe"); }
}
