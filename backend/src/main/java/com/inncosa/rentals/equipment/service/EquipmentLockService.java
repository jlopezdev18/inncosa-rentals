package com.inncosa.rentals.equipment.service;

import com.inncosa.rentals.equipment.domain.Equipment;
import com.inncosa.rentals.shared.error.ResourceNotFoundException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EquipmentLockService {
    private final EntityManager entityManager;

    public EquipmentLockService(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    // All occupancy writers must hold these locks through validation and commit.
    @Transactional(propagation = Propagation.MANDATORY)
    public Map<UUID, Equipment> lockAll(Collection<UUID> ids) {
        Map<UUID, Equipment> machines = new LinkedHashMap<>();
        for (UUID id : new TreeSet<>(ids)) {
            Equipment machine = entityManager.find(Equipment.class, id, LockModeType.PESSIMISTIC_WRITE);
            if (machine == null) throw new ResourceNotFoundException("La máquina " + id + " no existe");
            // A rental may already have loaded this entity before waiting on its lock.
            entityManager.refresh(machine, LockModeType.PESSIMISTIC_WRITE);
            machines.put(id, machine);
        }
        return machines;
    }
}
