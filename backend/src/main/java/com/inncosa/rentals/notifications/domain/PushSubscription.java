package com.inncosa.rentals.notifications.domain;

import com.inncosa.rentals.notifications.push.PushGateway;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** A browser where a user accepted notifications. */
@Entity
@Table(name = "push_subscriptions")
public class PushSubscription {
    @Id
    private UUID id;
    @Column(name = "user_id", nullable = false)
    private UUID userId;
    @Column(nullable = false, length = 2048, unique = true)
    private String endpoint;
    @Column(nullable = false, length = 100)
    private String p256dh;
    @Column(name = "auth_secret", nullable = false, length = 50)
    private String authSecret;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "last_success_at")
    private Instant lastSuccessAt;

    protected PushSubscription() { }

    public static PushSubscription create(UUID userId, String endpoint, String p256dh, String authSecret, Instant now) {
        PushSubscription subscription = new PushSubscription();
        subscription.id = UUID.randomUUID();
        subscription.userId = userId;
        subscription.endpoint = endpoint;
        subscription.p256dh = p256dh;
        subscription.authSecret = authSecret;
        subscription.createdAt = now;
        return subscription;
    }

    /** The same browser subscribed again, possibly signed in as someone else: it now belongs to that user. */
    public void renew(UUID userId, String p256dh, String authSecret, Instant now) {
        if (!userId.equals(this.userId)) createdAt = now;
        this.userId = userId;
        this.p256dh = p256dh;
        this.authSecret = authSecret;
    }

    public PushGateway.Target target() { return new PushGateway.Target(endpoint, p256dh, authSecret); }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getEndpoint() { return endpoint; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getLastSuccessAt() { return lastSuccessAt; }
}
