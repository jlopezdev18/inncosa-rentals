package com.inncosa.rentals.equipment.service;

import com.inncosa.rentals.availability.dto.AvailabilityWindow;
import com.inncosa.rentals.availability.service.AvailabilityService;
import com.inncosa.rentals.equipment.domain.MaintenancePeriod;
import com.inncosa.rentals.equipment.dto.*;
import com.inncosa.rentals.equipment.repository.*;
import com.inncosa.rentals.shared.error.ResourceNotFoundException;
import java.time.Clock;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MaintenancePeriodService {
    private static final String USER = "system";
    private final MaintenancePeriodRepository periods;
    private final EquipmentRepository equipment;
    private final EquipmentLockService locks;
    private final AvailabilityService availability;
    private final Clock clock;

    public MaintenancePeriodService(MaintenancePeriodRepository periods, EquipmentRepository equipment,
            EquipmentLockService locks, AvailabilityService availability, Clock clock) {
        this.periods = periods;
        this.equipment = equipment;
        this.locks = locks;
        this.availability = availability;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<MaintenancePeriodResponse> list(UUID equipmentId) {
        if (!equipment.existsById(equipmentId)) throw new ResourceNotFoundException("La máquina no existe");
        return periods.findAllByEquipmentIdOrderByStartDateAscIdAsc(equipmentId).stream()
                .map(MaintenancePeriodResponse::from).toList();
    }

    @Transactional
    public MaintenancePeriodResponse create(UUID equipmentId, MaintenancePeriodRequest request) {
        var machines = availability.requireAvailable(List.of(window(equipmentId, request)), null);
        var period = MaintenancePeriod.create(machines.get(equipmentId), request.startDate(), request.endDate(),
                request.reason(), clock.instant(), USER);
        return MaintenancePeriodResponse.from(periods.save(period));
    }

    @Transactional
    public MaintenancePeriodResponse update(UUID equipmentId, UUID periodId, MaintenancePeriodRequest request) {
        locks.lockAll(List.of(equipmentId));
        var period = get(equipmentId, periodId);
        period.requireCurrent();
        availability.requireAvailable(List.of(window(equipmentId, request)), periodId);
        period.update(request.startDate(), request.endDate(), request.reason(), clock.instant(), USER);
        return MaintenancePeriodResponse.from(period);
    }

    @Transactional
    public MaintenancePeriodResponse cancel(UUID equipmentId, UUID periodId) {
        locks.lockAll(List.of(equipmentId));
        var period = get(equipmentId, periodId);
        period.cancel(clock.instant(), USER);
        return MaintenancePeriodResponse.from(period);
    }

    private AvailabilityWindow window(UUID equipmentId, MaintenancePeriodRequest request) {
        return new AvailabilityWindow(equipmentId, request.startDate(), request.endDate());
    }

    private MaintenancePeriod get(UUID equipmentId, UUID periodId) {
        return periods.findByIdAndEquipmentId(periodId, equipmentId)
                .orElseThrow(() -> new ResourceNotFoundException("El periodo de mantenimiento no existe para esta máquina"));
    }
}
