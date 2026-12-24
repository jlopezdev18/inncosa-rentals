package com.inncosa.rentals.users.controller;

import com.inncosa.rentals.auth.security.CurrentUser;
import com.inncosa.rentals.users.dto.UserDtos.UserRequest;
import com.inncosa.rentals.users.dto.UserDtos.UserResponse;
import com.inncosa.rentals.users.dto.UserDtos.UserWithTemporaryPassword;
import com.inncosa.rentals.users.service.UserAdminService;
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
import org.springframework.web.bind.annotation.RestController;

/** Restricted to SUPERADMIN and ADMIN in SecurityConfig; UserAdminService decides whom each may manage. */
@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserAdminService service;

    public UserController(UserAdminService service) { this.service = service; }

    @GetMapping
    public List<UserResponse> list() { return service.list(); }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable UUID id) { return service.get(id); }

    @PostMapping
    public ResponseEntity<UserWithTemporaryPassword> create(@Valid @RequestBody UserRequest request) {
        UserWithTemporaryPassword created = service.create(request, CurrentUser.require());
        return ResponseEntity.created(URI.create("/api/v1/users/" + created.user().id())).body(created);
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable UUID id, @Valid @RequestBody UserRequest request) {
        return service.update(id, request, CurrentUser.require());
    }

    @PostMapping("/{id}/deactivate")
    public UserResponse deactivate(@PathVariable UUID id) { return service.deactivate(id, CurrentUser.require()); }

    @PostMapping("/{id}/activate")
    public UserResponse activate(@PathVariable UUID id) { return service.activate(id, CurrentUser.require()); }

    @PostMapping("/{id}/reset-password")
    public UserWithTemporaryPassword resetPassword(@PathVariable UUID id) {
        return service.resetPassword(id, CurrentUser.require());
    }
}
