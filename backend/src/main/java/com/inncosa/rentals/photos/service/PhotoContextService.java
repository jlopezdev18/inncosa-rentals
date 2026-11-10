package com.inncosa.rentals.photos.service;

import com.inncosa.rentals.equipment.domain.Equipment;
import com.inncosa.rentals.equipment.service.EquipmentLockService;
import com.inncosa.rentals.photos.domain.*;
import com.inncosa.rentals.rentals.repository.RentalRepository;
import com.inncosa.rentals.rentals.domain.RentalStatus;
import com.inncosa.rentals.shared.error.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class PhotoContextService {
    private final EquipmentLockService locks;
    private final RentalRepository rentals;

    public PhotoContextService(EquipmentLockService locks, RentalRepository rentals) {
        this.locks = locks;
        this.rentals = rentals;
    }

    public PhotoContext equipment(UUID equipmentId) {
        locks.lockAll(List.of(equipmentId));
        return new PhotoContext(equipmentId, null, null, PhotoType.EQUIPMENT);
    }

    public PhotoContext rental(UUID rentalId, UUID itemId, PhotoType type) {
        if (type != PhotoType.DELIVERY && type != PhotoType.RETURN) {
            throw new BadRequestException("Selecciona fotografía de entrega o devolución");
        }
        var rental = rentals.findForUpdate(rentalId)
                .orElseThrow(() -> new ResourceNotFoundException("La renta no existe"));
        if (rental.getStatus() == RentalStatus.DRAFT || rental.getStatus() == RentalStatus.CANCELLED) {
            throw new ConflictException("Confirma la renta antes de adjuntar evidencia");
        }
        var item = rental.getItems().stream().filter(candidate -> candidate.getId().equals(itemId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("La máquina no pertenece a esta renta"));
        return new PhotoContext(item.getEquipment().getId(), rentalId, itemId, type);
    }

    public Equipment lock(PhotoContext context) {
        // Rental operations already lock rental then equipment; preserve that order to avoid deadlocks.
        if (context.rentalId() != null) {
            var current = rental(context.rentalId(), context.rentalItemId(), context.photoType());
            if (!current.equals(context)) throw new ConflictException("El contexto de la fotografía cambió");
        }
        return locks.lockAll(List.of(context.equipmentId())).get(context.equipmentId());
    }
}
