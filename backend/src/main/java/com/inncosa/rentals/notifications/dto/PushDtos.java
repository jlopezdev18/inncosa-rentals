package com.inncosa.rentals.notifications.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class PushDtos {
    private PushDtos() { }

    /** @param publicKey the applicationServerKey for PushManager.subscribe; null while push is off */
    public record PushConfigResponse(boolean enabled, String publicKey) { }

    /** The shape of PushSubscription.toJSON() in the browser. */
    public record SubscriptionRequest(
            @NotBlank @Size(max = 2048) String endpoint,
            @NotNull @Valid Keys keys) {
        public record Keys(@NotBlank @Size(max = 100) String p256dh, @NotBlank @Size(max = 50) String auth) { }
    }

    public record UnsubscribeRequest(@NotBlank @Size(max = 2048) String endpoint) { }

    /** @param delivered browsers of this user that accepted the message */
    public record TestPushResponse(int delivered) { }
}
