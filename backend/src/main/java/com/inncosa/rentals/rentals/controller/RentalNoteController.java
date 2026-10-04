package com.inncosa.rentals.rentals.controller;
import com.inncosa.rentals.rentals.dto.*;
import com.inncosa.rentals.rentals.service.RentalNoteService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/rentals/{id}/notes")
public class RentalNoteController {
    private final RentalNoteService service;
    public RentalNoteController(RentalNoteService service) { this.service = service; }
    @GetMapping public List<RentalNoteResponse> list(@PathVariable UUID id) { return service.list(id); }
    @GetMapping("/{noteId}") public RentalNoteResponse find(@PathVariable UUID id, @PathVariable UUID noteId) {
        return service.find(id, noteId);
    }
    @PostMapping public ResponseEntity<RentalNoteResponse> create(@PathVariable UUID id, @Valid @RequestBody RentalNoteCreateRequest request) {
        var response = service.create(id, request);
        return ResponseEntity.created(URI.create("/api/v1/rentals/" + id + "/notes/" + response.id())).body(response);
    }
    @PutMapping("/{noteId}") public RentalNoteResponse update(@PathVariable UUID id, @PathVariable UUID noteId,
            @Valid @RequestBody RentalNoteUpdateRequest request) { return service.update(id, noteId, request); }
}
