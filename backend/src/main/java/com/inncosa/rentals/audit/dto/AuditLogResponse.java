package com.inncosa.rentals.audit.dto;
import com.inncosa.rentals.audit.domain.*;
import java.time.Instant;
import java.util.*;
public record AuditLogResponse(UUID id, String actor, AuditAction action, AuditEntityType entityType,
        UUID entityId, UUID equipmentId, UUID rentalId, Instant timestamp,
        List<String> changedFields, Map<String, Object> previousValues, Map<String, Object> newValues) { }
