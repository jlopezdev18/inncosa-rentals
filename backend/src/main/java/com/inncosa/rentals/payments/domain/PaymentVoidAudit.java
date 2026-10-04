package com.inncosa.rentals.payments.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_void_audits")
public class PaymentVoidAudit {
    @Id private UUID id;
    @Column(name = "payment_id", nullable = false) private UUID paymentId;
    @Column(name = "previous_status", nullable = false, length = 30) private String previousStatus;
    @Column(name = "new_status", nullable = false, length = 30) private String newStatus;
    @Column(nullable = false, length = 2000) private String reason;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "created_by", nullable = false, length = 120) private String createdBy;

    protected PaymentVoidAudit() { }
    public PaymentVoidAudit(UUID paymentId, String reason, Instant now, String user) {
        this.id = UUID.randomUUID();
        this.paymentId = paymentId;
        this.previousStatus = "RECORDED";
        this.newStatus = "VOIDED";
        this.reason = reason;
        this.createdAt = now;
        this.createdBy = user;
    }
}
