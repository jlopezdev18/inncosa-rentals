package com.inncosa.rentals.rentals.domain;

import com.inncosa.rentals.clients.domain.Client;
import com.inncosa.rentals.payments.domain.*;
import com.inncosa.rentals.shared.error.ConflictException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "rentals")
public class Rental {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "client_id", nullable = false)
    private Client client;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RentalStatus status;
    @Column(nullable = false, length = 3)
    private String currency;
    @OneToMany(mappedBy = "rental", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<RentalItem> items = new ArrayList<>();
    @OneToMany(mappedBy = "rental", cascade = CascadeType.ALL)
    @OrderBy("createdAt ASC, id ASC")
    private List<Payment> payments = new ArrayList<>();
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "created_by", nullable = false, length = 120)
    private String createdBy;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    @Column(name = "updated_by", nullable = false, length = 120)
    private String updatedBy;
    @Column(name = "cancelled_at")
    private Instant cancelledAt;
    @Column(name = "cancelled_by", length = 120)
    private String cancelledBy;
    @Column(name = "cancellation_reason", length = 2000)
    private String cancellationReason;

    protected Rental() { }

    public static Rental create(Client client, Instant now, String user) {
        Rental rental = new Rental();
        rental.id = UUID.randomUUID();
        rental.client = client;
        rental.status = RentalStatus.DRAFT;
        rental.currency = "HNL";
        rental.createdAt = now;
        rental.createdBy = user;
        rental.touch(now, user);
        return rental;
    }

    public void requireDraft() {
        if (status != RentalStatus.DRAFT) {
            throw new ConflictException(status == RentalStatus.CANCELLED
                    ? "La renta cancelada no se puede editar" : "La renta confirmada no se puede editar");
        }
    }

    public void clearItems() { requireDraft(); items.clear(); }

    public void requireEditableDraft() {
        requireDraft();
        if (payments.stream().anyMatch(Payment::isRecorded)) {
            throw new ConflictException("Anula los pagos registrados antes de editar el acuerdo del borrador");
        }
    }

    public void addPayment(Payment payment, Instant now, String user) {
        payments.add(payment);
        touch(now, user);
    }

    public void refreshOverdueStatus(LocalDate today) {
        if (status == RentalStatus.OVERDUE && items.stream().noneMatch(item -> item.getActualReturnDate() == null
                && (item.getStatus() == RentalStatus.OVERDUE
                    || (item.getStatus() == RentalStatus.ACTIVE && item.getExpectedReturnDate().isBefore(today))))) {
            status = RentalStatus.ACTIVE;
        }
    }

    public void replaceDraft(Client client, List<RentalItem> replacements, Instant now, String user) {
        requireDraft();
        this.client = client;
        items.addAll(replacements);
        touch(now, user);
    }

    public void confirm(Instant now, String user) {
        if (status == RentalStatus.RESERVED) return;
        requireDraft();
        items.forEach(item -> item.reserve(now, user));
        status = RentalStatus.RESERVED;
        touch(now, user);
    }

    /**
     * Frees the machines' dates. Only a draft or a reservation can be cancelled: once a machine has gone
     * out, the rental ends with its return. Recorded payments are kept; voiding them is a separate step.
     * Repeating the same cancellation changes nothing.
     */
    public void cancel(String reason, Instant now, String user) {
        if (status == RentalStatus.CANCELLED) {
            if (cancellationReason != null && !cancellationReason.equals(reason)) {
                throw new ConflictException("La renta ya fue cancelada con otro motivo");
            }
            return;
        }
        if (status != RentalStatus.DRAFT && status != RentalStatus.RESERVED) {
            throw new ConflictException("Solo se pueden cancelar borradores y reservas; una renta entregada se cierra con su devolución");
        }
        items.forEach(item -> item.cancel(now, user));
        status = RentalStatus.CANCELLED;
        cancelledAt = now;
        cancelledBy = user;
        cancellationReason = reason;
        touch(now, user);
    }

    public void touch(Instant now, String user) { updatedAt = now; updatedBy = user; }
    public BigDecimal getSubtotal() {
        return items.stream().map(RentalItem::getAgreedPrice).reduce(new BigDecimal("0.00"), BigDecimal::add);
    }
    public BigDecimal getExtensionTotal() {
        return items.stream().flatMap(item -> item.getExtensions().stream()).map(RentalExtension::getAdditionalPrice)
                .reduce(new BigDecimal("0.00"), BigDecimal::add);
    }
    public BigDecimal getGrandTotal() { return getSubtotal().add(getExtensionTotal()); }
    public BigDecimal getTotalPaid() {
        return payments.stream().filter(Payment::isReceived).map(Payment::getAmount)
                .reduce(new BigDecimal("0.00"), BigDecimal::add);
    }
    public BigDecimal getPendingBalance() { return getGrandTotal().subtract(getTotalPaid()); }
    public BigDecimal getCreditTotal() {
        return payments.stream().filter(p -> p.isRecorded() && p.getPaymentMethod() == PaymentMethod.CREDIT)
                .map(Payment::getAmount).reduce(new BigDecimal("0.00"), BigDecimal::add);
    }
    public FinancialStatus getFinancialStatus() {
        if (getPendingBalance().signum() == 0) return FinancialStatus.PAID;
        if (getTotalPaid().signum() > 0) return FinancialStatus.PARTIALLY_PAID;
        return getCreditTotal().signum() > 0 ? FinancialStatus.CREDIT_PENDING : FinancialStatus.UNPAID;
    }
    public UUID getId() { return id; }
    public Client getClient() { return client; }
    public RentalStatus getStatus() { return status; }
    public String getCurrency() { return currency; }
    public List<RentalItem> getItems() { return List.copyOf(items); }
    public List<Payment> getPayments() { return List.copyOf(payments); }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getUpdatedBy() { return updatedBy; }
    public Instant getCancelledAt() { return cancelledAt; }
    public String getCancelledBy() { return cancelledBy; }
    public String getCancellationReason() { return cancellationReason; }
}
