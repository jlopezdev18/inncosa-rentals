package com.inncosa.rentals.payments.domain;

import com.inncosa.rentals.payments.dto.PaymentRequest;
import com.inncosa.rentals.rentals.domain.Rental;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;

@Entity
@Table(name = "payments")
public class Payment {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rental_id", nullable = false) private Rental rental;
    @Column(name = "request_id", nullable = false) private UUID requestId;
    @Column(nullable = false, precision = 23, scale = 2) private BigDecimal amount;
    @Enumerated(EnumType.STRING)
    @Column(name = "payment_method", nullable = false, length = 30) private PaymentMethod paymentMethod;
    @Column(length = 200) private String reference;
    @Column(name = "payment_date", nullable = false) private LocalDate paymentDate;
    @Column(length = 2000) private String notes;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30) private PaymentStatus status;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "created_by", nullable = false, length = 120) private String createdBy;
    @Column(name = "voided_at") private Instant voidedAt;
    @Column(name = "voided_by", length = 120) private String voidedBy;
    @Column(name = "void_reason", length = 2000) private String voidReason;

    protected Payment() { }
    public static Payment create(Rental rental, PaymentRequest request, Instant now, String user) {
        Payment payment = new Payment();
        payment.id = UUID.randomUUID();
        payment.rental = rental;
        payment.requestId = request.requestId();
        payment.amount = request.amount().setScale(2);
        payment.paymentMethod = request.paymentMethod();
        payment.reference = request.reference();
        payment.paymentDate = request.paymentDate();
        payment.notes = request.notes();
        payment.status = PaymentStatus.RECORDED;
        payment.createdAt = now;
        payment.createdBy = user;
        return payment;
    }
    public boolean matches(PaymentRequest request) {
        return amount.compareTo(request.amount()) == 0 && paymentMethod == request.paymentMethod()
                && Objects.equals(reference, request.reference()) && paymentDate.equals(request.paymentDate())
                && Objects.equals(notes, request.notes());
    }
    public void voidPayment(String reason, Instant now, String user) {
        status = PaymentStatus.VOIDED;
        voidedAt = now;
        voidedBy = user;
        voidReason = reason;
    }
    public boolean isRecorded() { return status == PaymentStatus.RECORDED; }
    public boolean isReceived() { return isRecorded() && paymentMethod != PaymentMethod.CREDIT; }
    public UUID getId() { return id; }
    public UUID getRequestId() { return requestId; }
    public BigDecimal getAmount() { return amount; }
    public PaymentMethod getPaymentMethod() { return paymentMethod; }
    public String getReference() { return reference; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public String getNotes() { return notes; }
    public PaymentStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
    public Instant getVoidedAt() { return voidedAt; }
    public String getVoidedBy() { return voidedBy; }
    public String getVoidReason() { return voidReason; }
}
