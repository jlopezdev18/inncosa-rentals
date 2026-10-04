package com.inncosa.rentals.rentals.controller;

import com.inncosa.rentals.rentals.dto.*;
import com.inncosa.rentals.rentals.service.RentalExtensionService;
import com.inncosa.rentals.shared.error.ResourceNotFoundException;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/rentals/{rentalId}/items/{itemId}/extensions")
public class RentalExtensionController {
    private final RentalExtensionService service;
    public RentalExtensionController(RentalExtensionService service) { this.service = service; }
    @GetMapping
    public List<RentalExtensionResponse> list(@PathVariable UUID rentalId, @PathVariable UUID itemId) {
        return service.list(rentalId, itemId);
    }
    @GetMapping("/{extensionId}")
    public RentalExtensionResponse find(@PathVariable UUID rentalId, @PathVariable UUID itemId, @PathVariable UUID extensionId) {
        return service.list(rentalId, itemId).stream().filter(e -> e.id().equals(extensionId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("La extensión de esta máquina no existe"));
    }
    @PostMapping
    public ResponseEntity<RentalExtensionResponse> create(@PathVariable UUID rentalId, @PathVariable UUID itemId,
            @Valid @RequestBody RentalExtensionRequest request) {
        RentalExtensionResponse response = service.create(rentalId, itemId, request);
        return ResponseEntity.created(URI.create("/api/v1/rentals/" + rentalId + "/items/" + itemId + "/extensions/" + response.id())).body(response);
    }
}
