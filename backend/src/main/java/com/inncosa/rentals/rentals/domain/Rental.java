package com.inncosa.rentals.rentals.domain;

import com.inncosa.rentals.clients.domain.Client;
import com.inncosa.rentals.shared.error.ConflictException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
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
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "created_by", nullable = false, length = 120)
    private String createdBy;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    @Column(name = "updated_by", nullable = false, length = 120)
    private String updatedBy;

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
            throw new ConflictException("La renta confirmada no se puede editar");
        }
    }

    public void clearItems() { requireDraft(); items.clear(); }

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

    private void touch(Instant now, String user) { updatedAt = now; updatedBy = user; }
    public BigDecimal getSubtotal() {
        return items.stream().map(RentalItem::getAgreedPrice).reduce(new BigDecimal("0.00"), BigDecimal::add);
    }
    public UUID getId() { return id; }
    public Client getClient() { return client; }
    public RentalStatus getStatus() { return status; }
    public String getCurrency() { return currency; }
    public List<RentalItem> getItems() { return List.copyOf(items); }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getUpdatedBy() { return updatedBy; }
}
