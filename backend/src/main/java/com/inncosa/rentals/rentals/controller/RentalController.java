package com.inncosa.rentals.rentals.controller;

import com.inncosa.rentals.rentals.dto.*;
import com.inncosa.rentals.rentals.service.RentalService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/rentals")
public class RentalController {
    private final RentalService service;
    public RentalController(RentalService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<RentalResponse> create(@Valid @RequestBody RentalRequest request) {
        RentalResponse response = service.create(request);
        return ResponseEntity.created(URI.create("/api/v1/rentals/" + response.id())).body(response);
    }
    @GetMapping
    public List<RentalResponse> findAll() { return service.findAll(); }
    @GetMapping("/{id}")
    public RentalResponse findById(@PathVariable UUID id) { return service.findById(id); }
    @PutMapping("/{id}")
    public RentalResponse update(@PathVariable UUID id, @Valid @RequestBody RentalRequest request) {
        return service.update(id, request);
    }
    /** Previews what confirming these items would conflict with; it reserves nothing. */
    @PostMapping("/availability")
    public AvailabilityCheckResponse checkAvailability(@Valid @RequestBody AvailabilityCheckRequest request) {
        return service.checkAvailability(request);
    }
    @PostMapping("/{id}/confirm")
    public RentalResponse confirm(@PathVariable UUID id) { return service.confirm(id); }
    @PostMapping("/{id}/cancel")
    public RentalResponse cancel(@PathVariable UUID id, @Valid @RequestBody RentalCancelRequest request) {
        return service.cancel(id, request);
    }
}
