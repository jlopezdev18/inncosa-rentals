package com.inncosa.rentals.equipment.controller;

import com.inncosa.rentals.equipment.dto.*;
import com.inncosa.rentals.equipment.service.MaintenancePeriodService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/equipment/{id}/maintenance-periods")
public class MaintenancePeriodController {
    private final MaintenancePeriodService service;

    public MaintenancePeriodController(MaintenancePeriodService service) { this.service = service; }

    @GetMapping
    public List<MaintenancePeriodResponse> list(@PathVariable UUID id) { return service.list(id); }

    @PostMapping
    public ResponseEntity<MaintenancePeriodResponse> create(@PathVariable UUID id,
            @Valid @RequestBody MaintenancePeriodRequest request) {
        var response = service.create(id, request);
        return ResponseEntity.created(URI.create("/api/v1/equipment/" + id + "/maintenance-periods/" + response.id()))
                .body(response);
    }

    @PutMapping("/{periodId}")
    public MaintenancePeriodResponse update(@PathVariable UUID id, @PathVariable UUID periodId,
            @Valid @RequestBody MaintenancePeriodRequest request) { return service.update(id, periodId, request); }

    @DeleteMapping("/{periodId}")
    public MaintenancePeriodResponse cancel(@PathVariable UUID id, @PathVariable UUID periodId) {
        return service.cancel(id, periodId);
    }
}
