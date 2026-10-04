package com.inncosa.rentals.audit.service;

import com.inncosa.rentals.audit.domain.*;
import com.inncosa.rentals.audit.dto.*;
import com.inncosa.rentals.audit.repository.AuditLogRepository;
import com.inncosa.rentals.shared.error.BadRequestException;
import com.inncosa.rentals.shared.security.CurrentActor;
import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

@Service
public class AuditService {
    private static final JsonMapper JSON = JsonMapper.builder().build();
    private final AuditLogRepository logs;
    private final Clock clock;
    public AuditService(AuditLogRepository logs, Clock clock) { this.logs = logs; this.clock = clock; }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AuditAction action, AuditEntityType type, UUID id, UUID equipmentId, UUID rentalId,
            AuditSnapshot previous, AuditSnapshot current) {
        Set<String> changed = current.changesFrom(previous);
        if (changed.isEmpty()) return;
        logs.save(new AuditLog(CurrentActor.name(), action, type, id, equipmentId, rentalId,
                clock.instant().truncatedTo(ChronoUnit.MICROS), JSON.writeValueAsString(changed),
                JSON.writeValueAsString(previous.changedValues(changed)),
                JSON.writeValueAsString(current.changedValues(changed))));
    }

    @Transactional(readOnly = true)
    public AuditPageResponse list(AuditEntityType type, UUID id, AuditAction action,
            Instant from, Instant to, int page, int size) {
        if (page < 0 || size < 1 || size > 100 || (from != null && to != null && from.isAfter(to))) {
            throw new BadRequestException("Filtros o paginación de auditoría inválidos");
        }
        Specification<AuditLog> filter = (root, query, cb) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();
            if (type != null) predicates.add(cb.equal(root.get("entityType"), type));
            if (id != null) predicates.add(cb.equal(root.get("entityId"), id));
            if (action != null) predicates.add(cb.equal(root.get("action"), action));
            if (from != null) predicates.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), from));
            if (to != null) predicates.add(cb.lessThanOrEqualTo(root.get("occurredAt"), to));
            return cb.and(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
        };
        var result = logs.findAll(filter, PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "occurredAt", "id")));
        return new AuditPageResponse(result.getContent().stream().map(log -> new AuditLogResponse(
                log.getId(), log.getActor(), log.getAction(), log.getEntityType(), log.getEntityId(),
                log.getEquipmentId(), log.getRentalId(), log.getOccurredAt(),
                JSON.readValue(log.getChangedFields(), new TypeReference<List<String>>() { }),
                JSON.readValue(log.getPreviousValues(), new TypeReference<Map<String, Object>>() { }),
                JSON.readValue(log.getNewValues(), new TypeReference<Map<String, Object>>() { }))).toList(),
                result.getTotalElements(), page, size);
    }
}
