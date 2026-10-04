package com.inncosa.rentals.rentals.service;

import com.inncosa.rentals.clients.domain.Client;
import com.inncosa.rentals.availability.dto.AvailabilityWindow;
import com.inncosa.rentals.availability.service.AvailabilityService;
import com.inncosa.rentals.clients.repository.ClientRepository;
import com.inncosa.rentals.equipment.domain.Equipment;
import com.inncosa.rentals.equipment.domain.EquipmentStatus;
import com.inncosa.rentals.equipment.repository.EquipmentRepository;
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
    private static final String USER = "system";
    private final RentalRepository rentals;
    private final ClientRepository clients;
    private final EquipmentRepository equipment;
    private final RentalMapper mapper;
    private final Clock clock;
    private final AvailabilityService availability;

    public RentalService(RentalRepository rentals, ClientRepository clients, EquipmentRepository equipment,
            RentalMapper mapper, Clock clock, AvailabilityService availability) {
        this.rentals = rentals;
        this.clients = clients;
        this.equipment = equipment;
        this.mapper = mapper;
        this.clock = clock;
        this.availability = availability;
    }

    @Transactional
    public RentalResponse create(RentalRequest request) {
        Client client = getClient(request.clientId());
        Instant now = clock.instant();
        Rental rental = Rental.create(client, now, USER);
        rental.replaceDraft(client, buildItems(rental, request, now), now, USER);
        return mapper.toResponse(rentals.save(rental));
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
        Rental rental = locked(id);
        rental.requireEditableDraft();
        Client client = getClient(request.clientId());
        Instant now = clock.instant();
        List<RentalItem> items = buildItems(rental, request, now);
        // Delete old draft items before inserting replacements with the same equipment IDs.
        rental.clearItems();
        rentals.flush();
        rental.replaceDraft(client, items, now, USER);
        return mapper.toResponse(rental);
    }

    @Transactional
    public RentalResponse confirm(UUID id) {
        Rental rental = locked(id);
        if (rental.getStatus() == RentalStatus.RESERVED) return mapper.toResponse(rental);
        rental.requireDraft();
        var machines = availability.requireAvailable(rental.getItems().stream().map(item ->
                new AvailabilityWindow(item.getEquipment().getId(), item.getStartDate(), item.getExpectedReturnDate())).toList(), null);
        machines.values().forEach(this::requireUsable);
        rental.confirm(clock.instant(), USER);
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
                    item.quantity().intValueExact(), item.startDate(), item.expectedReturnDate(), now, USER));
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
