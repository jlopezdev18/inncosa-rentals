package com.inncosa.rentals.rentals.service;

import com.inncosa.rentals.clients.domain.Client;
import com.inncosa.rentals.audit.domain.*;
import com.inncosa.rentals.audit.service.*;
import com.inncosa.rentals.shared.security.CurrentActor;
import com.inncosa.rentals.availability.dto.AvailabilityWindow;
import com.inncosa.rentals.availability.service.AvailabilityService;
import com.inncosa.rentals.clients.repository.ClientRepository;
import com.inncosa.rentals.equipment.domain.Equipment;
import com.inncosa.rentals.equipment.domain.EquipmentStatus;
import com.inncosa.rentals.equipment.repository.EquipmentRepository;
import com.inncosa.rentals.payments.service.PaymentService;
import com.inncosa.rentals.rentals.domain.*;
import com.inncosa.rentals.rentals.dto.*;
import com.inncosa.rentals.rentals.repository.RentalRepository;
import com.inncosa.rentals.shared.error.*;
import java.time.Clock;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RentalService {
    private final RentalRepository rentals;
    private final ClientRepository clients;
    private final EquipmentRepository equipment;
    private final RentalMapper mapper;
    private final Clock clock;
    private final AvailabilityService availability;
    private final AuditService audit;
    private final PaymentService payments;

    public RentalService(RentalRepository rentals, ClientRepository clients, EquipmentRepository equipment,
            RentalMapper mapper, Clock clock, AvailabilityService availability, AuditService audit,
            PaymentService payments) {
        this.rentals = rentals;
        this.clients = clients;
        this.equipment = equipment;
        this.mapper = mapper;
        this.clock = clock;
        this.availability = availability;
        this.audit = audit;
        this.payments = payments;
    }

    @Transactional
    public RentalResponse create(RentalRequest request) {
        Client client = getClient(request.clientId());
        Instant now = clock.instant();
        Rental draft = Rental.create(client, now, CurrentActor.name());
        draft.replaceDraft(client, buildItems(draft, request, now), now, CurrentActor.name());
        // The id is assigned up front, so save() merges and returns the managed copy; keep using that one,
        // because payments are added to the managed instance and the response must include them.
        Rental rental = rentals.save(draft);
        audit.record(AuditAction.CREATE, AuditEntityType.RENTAL, rental.getId(), null, rental.getId(),
                new AuditSnapshot(), BusinessAuditSnapshots.rental(rental));
        // Same transaction: an invalid payment rolls back the whole rental.
        request.initialPayments().forEach(payment -> payments.create(rental.getId(), payment));
        return mapper.toResponse(rental);
    }

    @Transactional(readOnly = true)
    public List<RentalResponse> findAll() {
        return rentals.findAllByOrderByCreatedAtDescIdDesc().stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RentalResponse findById(UUID id) {
        return mapper.toResponse(rentals.findById(id).orElseThrow(() -> missing("La renta")));
    }

    @Transactional
    public RentalResponse update(UUID id, RentalRequest request) {
        if (!request.initialPayments().isEmpty()) {
            throw new BadRequestException("Los pagos de una renta existente se registran desde su detalle");
        }
        Rental rental = locked(id);
        rental.requireEditableDraft();
        Client client = getClient(request.clientId());
        Instant now = clock.instant();
        List<RentalItem> items = buildItems(rental, request, now);
        var previous = BusinessAuditSnapshots.rental(rental);
        var next = BusinessAuditSnapshots.rental(client.getId(), rental.getStatus(), rental.getCurrency(), items);
        if (next.changesFrom(previous).isEmpty()) return mapper.toResponse(rental);
        // Delete old draft items before inserting replacements with the same equipment IDs.
        rental.clearItems();
        rentals.flush();
        rental.replaceDraft(client, items, now, CurrentActor.name());
        audit.record(AuditAction.UPDATE, AuditEntityType.RENTAL, id, null, id, previous, next);
        return mapper.toResponse(rental);
    }

    public AvailabilityCheckResponse checkAvailability(AvailabilityCheckRequest request) {
        return new AvailabilityCheckResponse(availability.findConflicts(request.items().stream().map(item ->
                new AvailabilityWindow(item.equipmentId(), item.startDate(), item.expectedReturnDate())).toList()));
    }

    @Transactional
    public RentalResponse confirm(UUID id) {
        Rental rental = locked(id);
        if (rental.getStatus() == RentalStatus.RESERVED) return mapper.toResponse(rental);
        rental.requireDraft();
        var machines = availability.requireAvailable(rental.getItems().stream().map(item ->
                new AvailabilityWindow(item.getEquipment().getId(), item.getStartDate(), item.getExpectedReturnDate())).toList(), null);
        machines.values().forEach(this::requireUsable);
        var previous = BusinessAuditSnapshots.rental(rental);
        rental.confirm(clock.instant(), CurrentActor.name());
        audit.record(AuditAction.CONFIRM, AuditEntityType.RENTAL, id, null, id, previous, BusinessAuditSnapshots.rental(rental));
        return mapper.toResponse(rental);
    }

    @Transactional
    public RentalResponse cancel(UUID id, RentalCancelRequest request) {
        Rental rental = locked(id);
        var previous = BusinessAuditSnapshots.rental(rental);
        rental.cancel(request.reason(), clock.instant(), CurrentActor.name());
        // Records nothing when repeating a cancellation, since nothing changed.
        audit.record(AuditAction.CANCEL, AuditEntityType.RENTAL, id, null, id, previous, BusinessAuditSnapshots.rental(rental));
        return mapper.toResponse(rental);
    }

    private List<RentalItem> buildItems(Rental rental, RentalRequest request, Instant now) {
        Set<UUID> ids = request.items().stream().map(RentalItemRequest::equipmentId).collect(Collectors.toSet());
        if (ids.size() != request.items().size()) {
            throw new BadRequestException("Una máquina no puede repetirse dentro de la renta");
        }
        Map<UUID, Equipment> machines = equipment.findAllById(ids).stream()
                .collect(Collectors.toMap(Equipment::getId, Function.identity()));
        List<RentalItem> items = new ArrayList<>();
        for (RentalItemRequest item : request.items()) {
            Equipment machine = machines.get(item.equipmentId());
            if (machine == null) throw missing("La máquina " + item.equipmentId());
            requireUsable(machine);
            items.add(RentalItem.create(rental, machine, items.size(), item.pricingType(), item.unitPrice(),
                    item.quantity() == null ? null : item.quantity().intValueExact(), item.agreedPrice(),
                    item.startDate(), item.expectedReturnDate(), now, CurrentActor.name()));
        }
        return items;
    }

    private void requireUsable(Equipment machine) {
        if (machine.getStatus() == EquipmentStatus.INACTIVE || machine.getStatus() == EquipmentStatus.MAINTENANCE) {
            throw new ConflictException("La máquina " + machine.getCode() + " está inactiva o en mantenimiento");
        }
    }
    private Rental locked(UUID id) { return rentals.findForUpdate(id).orElseThrow(() -> missing("La renta")); }
    private Client getClient(UUID id) { return clients.findById(id).orElseThrow(() -> missing("El cliente")); }
    private ResourceNotFoundException missing(String resource) {
        return new ResourceNotFoundException(resource + " no existe");
    }
}
