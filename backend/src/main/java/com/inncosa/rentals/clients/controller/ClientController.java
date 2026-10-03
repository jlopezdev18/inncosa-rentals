package com.inncosa.rentals.clients.controller;

import com.inncosa.rentals.clients.dto.ClientRequest;
import com.inncosa.rentals.clients.dto.ClientResponse;
import com.inncosa.rentals.clients.service.ClientService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/clients")
public class ClientController {

    private final ClientService service;

    public ClientController(ClientService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ClientResponse> create(@Valid @RequestBody ClientRequest request) {
        ClientResponse response = service.create(request);
        return ResponseEntity.created(URI.create("/api/v1/clients/" + response.id())).body(response);
    }

    @GetMapping
    public List<ClientResponse> findAll(@RequestParam(defaultValue = "") String search) {
        return service.findAll(search);
    }

    @GetMapping("/{id}")
    public ClientResponse findById(@PathVariable UUID id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    public ClientResponse update(@PathVariable UUID id, @Valid @RequestBody ClientRequest request) {
        return service.update(id, request);
    }
}
