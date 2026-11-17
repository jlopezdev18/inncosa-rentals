package com.inncosa.rentals.rentals.domain;

import com.inncosa.rentals.equipment.domain.Equipment;
import com.inncosa.rentals.shared.error.BadRequestException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import com.inncosa.rentals.shared.error.ConflictException;

@Entity
@Table(name = "rental_items")
public class RentalItem {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rental_id", nullable = false)
    private Rental rental;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "equipment_id", nullable = false)
    private Equipment equipment;
    @Column(name = "item_position", nullable = false)
    private int position;
    @Enumerated(EnumType.STRING)
    @Column(name = "pricing_type", nullable = false, length = 30)
    private PricingType pricingType;
    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice;
    @Column(nullable = false)
    private int quantity;
    @Column(name = "agreed_price", nullable = false, precision = 21, scale = 2)
    private BigDecimal agreedPrice;
    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;
    @Column(name = "expected_return_date", nullable = false)
    private LocalDate expectedReturnDate;
    @Column(name = "actual_return_date")
    private LocalDate actualReturnDate;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RentalStatus status;
    @OneToMany(mappedBy = "item", cascade = CascadeType.ALL)
    // Each extension advances this date, preserving the chain even if audit timestamps tie.
    @OrderBy("newReturnDate ASC")
    private List<RentalExtension> extensions = new ArrayList<>();
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "created_by", nullable = false, length = 120)
    private String createdBy;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    @Column(name = "updated_by", nullable = false, length = 120)
    private String updatedBy;

    protected RentalItem() { }

    public static RentalItem create(Rental rental, Equipment equipment, int position,
            PricingType type, BigDecimal price, Integer quantity, LocalDate start, LocalDate end,
            Instant now, String user) {
        if (start == null || end == null || end.isBefore(start)) {
            throw new BadRequestException("La devolución esperada debe ser igual o posterior al inicio");
        }
        BigDecimal agreedPrice = RentalPrice.calculate(type, price, quantity);
        LocalDate expected = RentalPeriod.expectedReturn(type, start, quantity);
        if (expected != null && !expected.equals(end)) {
            throw new BadRequestException("La devolución esperada debe ser " + expected
                    + ": el inicio más la cantidad acordada");
        }
        RentalItem item = new RentalItem();
        item.id = UUID.randomUUID();
        item.rental = rental;
        item.equipment = equipment;
        item.position = position;
        item.agreedPrice = agreedPrice;
        item.pricingType = type;
        item.unitPrice = price.setScale(2);
        item.quantity = quantity;
        item.startDate = start;
        item.expectedReturnDate = end;
        item.status = RentalStatus.DRAFT;
        item.createdAt = now;
        item.createdBy = user;
        item.updatedAt = now;
        item.updatedBy = user;
        return item;
    }

    void reserve(Instant now, String user) {
        status = RentalStatus.RESERVED;
        updatedAt = now;
        updatedBy = user;
    }
    public void requireExtendable() {
        if (actualReturnDate != null || (status != RentalStatus.RESERVED && status != RentalStatus.ACTIVE && status != RentalStatus.OVERDUE)) {
            throw new ConflictException("Solo se pueden extender máquinas reservadas, activas o atrasadas sin devolución");
        }
    }
    public void addExtension(RentalExtension extension, LocalDate today, Instant now, String user) {
        requireExtendable();
        extensions.add(extension);
        expectedReturnDate = extension.getNewReturnDate();
        if (status == RentalStatus.OVERDUE && !expectedReturnDate.isBefore(today)) status = RentalStatus.ACTIVE;
        updatedAt = now;
        updatedBy = user;
    }
    public List<RentalExtension> getExtensions() { return List.copyOf(extensions); }
    public UUID getId() { return id; }
    public UUID getRentalId() { return rental.getId(); }
    public Equipment getEquipment() { return equipment; }
    public PricingType getPricingType() { return pricingType; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
    public BigDecimal getAgreedPrice() { return agreedPrice; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getExpectedReturnDate() { return expectedReturnDate; }
    public LocalDate getActualReturnDate() { return actualReturnDate; }
    public RentalStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
    public Instant getUpdatedAt() { return updatedAt; }
    public String getUpdatedBy() { return updatedBy; }
}
