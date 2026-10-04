package com.inncosa.rentals.payments.controller;

import com.inncosa.rentals.payments.dto.*;
import com.inncosa.rentals.payments.service.PaymentService;
import com.inncosa.rentals.shared.error.ResourceNotFoundException;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/rentals/{rentalId}/payments")
public class PaymentController {
    private final PaymentService service;
    public PaymentController(PaymentService service) { this.service = service; }
    @GetMapping
    public List<PaymentResponse> list(@PathVariable UUID rentalId) { return service.list(rentalId); }
    @GetMapping("/{paymentId}")
    public PaymentResponse find(@PathVariable UUID rentalId, @PathVariable UUID paymentId) {
        return service.list(rentalId).stream().filter(p -> p.id().equals(paymentId)).findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("El pago de esta renta no existe"));
    }
    @PostMapping
    public ResponseEntity<PaymentResponse> create(@PathVariable UUID rentalId, @Valid @RequestBody PaymentRequest request) {
        PaymentResponse response = service.create(rentalId, request);
        return ResponseEntity.created(URI.create("/api/v1/rentals/" + rentalId + "/payments/" + response.id())).body(response);
    }
    @PostMapping("/{paymentId}/void")
    public PaymentResponse voidPayment(@PathVariable UUID rentalId, @PathVariable UUID paymentId,
            @Valid @RequestBody PaymentVoidRequest request) { return service.voidPayment(rentalId, paymentId, request); }
}
