package com.inncosa.rentals.equipment.controller;
import com.inncosa.rentals.equipment.dto.*;
import com.inncosa.rentals.equipment.service.EquipmentNoteService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/equipment/{id}/notes")
public class EquipmentNoteController {
    private final EquipmentNoteService service;
    public EquipmentNoteController(EquipmentNoteService service) { this.service = service; }
    @GetMapping public List<EquipmentNoteResponse> list(@PathVariable UUID id) { return service.list(id); }
    @GetMapping("/{noteId}") public EquipmentNoteResponse find(@PathVariable UUID id, @PathVariable UUID noteId) {
        return service.find(id, noteId);
    }
    @PostMapping public ResponseEntity<EquipmentNoteResponse> create(@PathVariable UUID id, @Valid @RequestBody EquipmentNoteCreateRequest request) {
        var response = service.create(id, request);
        return ResponseEntity.created(URI.create("/api/v1/equipment/" + id + "/notes/" + response.id())).body(response);
    }
    @PutMapping("/{noteId}") public EquipmentNoteResponse update(@PathVariable UUID id, @PathVariable UUID noteId,
            @Valid @RequestBody EquipmentNoteUpdateRequest request) { return service.update(id, noteId, request); }
}
