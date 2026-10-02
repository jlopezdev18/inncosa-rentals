package com.inncosa.rentals.equipment.controller;

import com.inncosa.rentals.equipment.dto.EquipmentCreateRequest;
import com.inncosa.rentals.equipment.dto.EquipmentResponse;
import com.inncosa.rentals.equipment.dto.EquipmentStatusUpdateRequest;
import com.inncosa.rentals.equipment.dto.EquipmentUpdateRequest;
import com.inncosa.rentals.equipment.service.EquipmentService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/equipment")
public class EquipmentController {

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @PostMapping
    public ResponseEntity<EquipmentResponse> create(@Valid @RequestBody EquipmentCreateRequest request) {
        EquipmentResponse response = equipmentService.create(request);
        return ResponseEntity
                .created(URI.create("/api/v1/equipment/" + response.id()))
                .body(response);
    }

    @GetMapping
    public List<EquipmentResponse> findAll() {
        return equipmentService.findAll();
    }

    @GetMapping("/{id}")
    public EquipmentResponse findById(@PathVariable UUID id) {
        return equipmentService.findById(id);
    }

    @PutMapping("/{id}")
    public EquipmentResponse update(
            @PathVariable UUID id,
            @Valid @RequestBody EquipmentUpdateRequest request) {
        return equipmentService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public EquipmentResponse updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody EquipmentStatusUpdateRequest request) {
        return equipmentService.updateStatus(id, request);
    }

    @DeleteMapping("/{id}")
    public EquipmentResponse delete(@PathVariable UUID id) {
        return equipmentService.markInactive(id);
    }
}
