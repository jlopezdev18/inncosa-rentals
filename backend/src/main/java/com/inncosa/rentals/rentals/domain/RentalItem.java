package com.inncosa.rentals.rentals.domain;

import com.inncosa.rentals.equipment.domain.Equipment;
import com.inncosa.rentals.shared.error.BadRequestException;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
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

    /**
     * The quantity always comes from the dates. Pass either {@code total} (the value of the rental,
     * with the unit price kept only as a reference) or {@code price} (multiplied by the quantity).
     * A {@code quantity} sent by the client must match the one derived from the dates.
     */
    public static RentalItem create(Rental rental, Equipment equipment, int position,
            PricingType type, BigDecimal price, Integer quantity, BigDecimal total,
            LocalDate start, LocalDate end, Instant now, String user) {
        if (start == null || end == null || end.isBefore(start)) {
            throw new BadRequestException("La devolución esperada debe ser igual o posterior al inicio");
        }
        if (type == null) throw new BadRequestException("La modalidad es obligatoria");
        int computed = RentalPeriod.quantity(type, start, end);
        if (quantity != null && quantity != computed) {
            throw new BadRequestException("La cantidad debe ser " + computed + " según las fechas de inicio y devolución");
        }
        if ((price == null) == (total == null)) {
            throw new BadRequestException("Indica el valor de la renta");
        }
        BigDecimal agreedPrice;
        BigDecimal unitPrice;
        if (total != null) {
            agreedPrice = RentalPrice.requireTotal(total);
            unitPrice = agreedPrice.divide(BigDecimal.valueOf(computed), 2, RoundingMode.UP);
        } else {
            agreedPrice = RentalPrice.calculate(type, price, computed);
            unitPrice = price.setScale(2);
        }
        RentalItem item = new RentalItem();
        item.id = UUID.randomUUID();
        item.rental = rental;
        item.equipment = equipment;
        item.position = position;
        item.agreedPrice = agreedPrice;
        item.pricingType = type;
        item.unitPrice = unitPrice;
        item.quantity = computed;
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
    void cancel(Instant now, String user) {
        status = RentalStatus.CANCELLED;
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
