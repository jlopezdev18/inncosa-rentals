package com.inncosa.rentals.notifications.controller;

import com.inncosa.rentals.auth.security.CurrentUser;
import com.inncosa.rentals.notifications.dto.PushDtos.PushConfigResponse;
import com.inncosa.rentals.notifications.dto.PushDtos.SubscriptionRequest;
import com.inncosa.rentals.notifications.dto.PushDtos.TestPushResponse;
import com.inncosa.rentals.notifications.dto.PushDtos.UnsubscribeRequest;
import com.inncosa.rentals.notifications.service.PushSubscriptionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Open to every signed-in user (SecurityConfig); each one only manages the browsers they subscribed. */
@RestController
@RequestMapping("/api/v1/notifications/push")
public class PushController {
    private final PushSubscriptionService service;

    public PushController(PushSubscriptionService service) { this.service = service; }

    @GetMapping("/config")
    public PushConfigResponse config() { return service.config(); }

    /** Saves this browser; sending the same endpoint again updates it. */
    @PutMapping("/subscription")
    public ResponseEntity<Void> subscribe(@Valid @RequestBody SubscriptionRequest request) {
        service.subscribe(CurrentUser.require().id(), request);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/subscription")
    public ResponseEntity<Void> unsubscribe(@Valid @RequestBody UnsubscribeRequest request) {
        service.unsubscribe(CurrentUser.require().id(), request.endpoint());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/test")
    public TestPushResponse test() {
        return new TestPushResponse(service.sendTest(CurrentUser.require().id()));
    }
}
