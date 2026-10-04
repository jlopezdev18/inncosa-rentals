package com.inncosa.rentals.equipment.service;

import com.inncosa.rentals.equipment.domain.Equipment;
import com.inncosa.rentals.audit.domain.*;
import com.inncosa.rentals.audit.service.*;
import com.inncosa.rentals.shared.security.CurrentActor;
import com.inncosa.rentals.equipment.domain.EquipmentCodeGenerator;
import com.inncosa.rentals.equipment.domain.EquipmentYearValidator;
import com.inncosa.rentals.equipment.dto.EquipmentCreateRequest;
import com.inncosa.rentals.equipment.dto.EquipmentMapper;
import com.inncosa.rentals.equipment.dto.EquipmentResponse;
import com.inncosa.rentals.equipment.dto.EquipmentStatusUpdateRequest;
import com.inncosa.rentals.equipment.dto.EquipmentUpdateRequest;
import com.inncosa.rentals.equipment.repository.EquipmentRepository;
import com.inncosa.rentals.shared.error.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EquipmentService {

    private final EquipmentRepository equipmentRepository;
    private final EquipmentCodeGenerator codeGenerator;
    private final EquipmentYearValidator yearValidator;
    private final EquipmentMapper equipmentMapper;
    private final Clock clock;
    private final EquipmentLockService locks;
    private final AuditService audit;

    public EquipmentService(
            EquipmentRepository equipmentRepository,
            EquipmentCodeGenerator codeGenerator,
            EquipmentYearValidator yearValidator,
            EquipmentMapper equipmentMapper,
            Clock clock, EquipmentLockService locks, AuditService audit) {
        this.equipmentRepository = equipmentRepository;
        this.codeGenerator = codeGenerator;
        this.yearValidator = yearValidator;
        this.equipmentMapper = equipmentMapper;
        this.clock = clock;
        this.locks = locks;
        this.audit = audit;
    }

    @Transactional
    public EquipmentResponse create(EquipmentCreateRequest request) {
        yearValidator.validate(request.year());

        String code = codeGenerator.format(equipmentRepository.getNextCodeSequenceValue());
        Instant now = clock.instant();
        Equipment equipment = Equipment.create(
                code,
                normalizeRequired(request.name()),
                normalizeRequired(request.description()),
                normalizeOptional(request.brand()),
                normalizeOptional(request.model()),
                request.year(),
                normalizeOptional(request.mainPhotoKey()),
                now,
                CurrentActor.name());

        equipmentRepository.save(equipment);
        audit.record(AuditAction.CREATE, AuditEntityType.EQUIPMENT, equipment.getId(), equipment.getId(), null,
                new AuditSnapshot(), BusinessAuditSnapshots.equipment(equipment));
        return equipmentMapper.toResponse(equipment);
    }

    @Transactional(readOnly = true)
    public List<EquipmentResponse> findAll() {
        return equipmentRepository.findAllByOrderByCodeAsc().stream()
                .map(equipmentMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public EquipmentResponse findById(UUID id) {
        return equipmentMapper.toResponse(getEquipment(id));
    }

    @Transactional
    public EquipmentResponse update(UUID id, EquipmentUpdateRequest request) {
        yearValidator.validate(request.year());

        // Hibernate writes the entity's status too; serialize detail edits with status changes.
        Equipment equipment = locks.lockAll(List.of(id)).get(id);
        var previous = BusinessAuditSnapshots.equipment(equipment);
        if (java.util.Objects.equals(equipment.getName(), normalizeRequired(request.name()))
                && java.util.Objects.equals(equipment.getDescription(), normalizeRequired(request.description()))
                && java.util.Objects.equals(equipment.getBrand(), normalizeOptional(request.brand()))
                && java.util.Objects.equals(equipment.getModel(), normalizeOptional(request.model()))
                && java.util.Objects.equals(equipment.getYear(), request.year())
                && java.util.Objects.equals(equipment.getMainPhotoKey(), normalizeOptional(request.mainPhotoKey()))) {
            return equipmentMapper.toResponse(equipment);
        }
        equipment.updateDetails(
                normalizeRequired(request.name()),
                normalizeRequired(request.description()),
                normalizeOptional(request.brand()),
                normalizeOptional(request.model()),
                request.year(),
                normalizeOptional(request.mainPhotoKey()),
                clock.instant(),
                CurrentActor.name());

        audit.record(AuditAction.UPDATE, AuditEntityType.EQUIPMENT, id, id, null, previous,
                BusinessAuditSnapshots.equipment(equipment));

        return equipmentMapper.toResponse(equipment);
    }

    @Transactional
    public EquipmentResponse updateStatus(UUID id, EquipmentStatusUpdateRequest request) {
        Equipment equipment = locks.lockAll(List.of(id)).get(id);
        if (equipment.getStatus() == request.status()) return equipmentMapper.toResponse(equipment);
        var previous = BusinessAuditSnapshots.equipment(equipment);
        equipment.changeStatus(request.status(), clock.instant(), CurrentActor.name());
        audit.record(AuditAction.STATUS_CHANGE, AuditEntityType.EQUIPMENT, id, id, null, previous,
                BusinessAuditSnapshots.equipment(equipment));
        return equipmentMapper.toResponse(equipment);
    }

    @Transactional
    public EquipmentResponse markInactive(UUID id) {
        Equipment equipment = locks.lockAll(List.of(id)).get(id);
        if (equipment.getStatus() == com.inncosa.rentals.equipment.domain.EquipmentStatus.INACTIVE) return equipmentMapper.toResponse(equipment);
        var previous = BusinessAuditSnapshots.equipment(equipment);
        equipment.markInactive(clock.instant(), CurrentActor.name());
        audit.record(AuditAction.STATUS_CHANGE, AuditEntityType.EQUIPMENT, id, id, null, previous,
                BusinessAuditSnapshots.equipment(equipment));
        return equipmentMapper.toResponse(equipment);
    }

    private Equipment getEquipment(UUID id) {
        return equipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Equipment was not found"));
    }

    private String normalizeRequired(String value) {
        return value.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
