package com.inncosa.rentals.rentals.dto;

import com.inncosa.rentals.payments.dto.PaymentRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.UUID;

/**
 * {@code payments} are optional and only accepted when creating a rental: they are recorded in the
 * same transaction, so the rental and its initial payments are saved together or not at all.
 * Later payments are registered on the rental itself.
 */
public record RentalRequest(@NotNull UUID clientId,
        @NotEmpty @Size(max = 100) List<@NotNull @Valid RentalItemRequest> items,
        @Size(max = 20) List<@NotNull @Valid PaymentRequest> payments) {

    public RentalRequest(UUID clientId, List<RentalItemRequest> items) {
        this(clientId, items, null);
    }

    public List<PaymentRequest> initialPayments() { return payments == null ? List.of() : payments; }
}
