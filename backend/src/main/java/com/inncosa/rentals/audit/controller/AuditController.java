package com.inncosa.rentals.audit.controller;
import com.inncosa.rentals.audit.domain.*;
import com.inncosa.rentals.audit.dto.AuditPageResponse;
import com.inncosa.rentals.audit.service.AuditService;
import java.time.Instant;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/v1/audit-logs")
public class AuditController {
    private final AuditService service;
    public AuditController(AuditService service) { this.service = service; }
    @GetMapping
    public AuditPageResponse list(@RequestParam(required = false) AuditEntityType entityType,
            @RequestParam(required = false) UUID entityId, @RequestParam(required = false) AuditAction action,
            @RequestParam(required = false) Instant from, @RequestParam(required = false) Instant to,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "25") int size) {
        return service.list(entityType, entityId, action, from, to, page, size);
    }
}
