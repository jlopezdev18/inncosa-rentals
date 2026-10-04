package com.inncosa.rentals.rentals.domain;

import com.inncosa.rentals.rentals.dto.RentalExtensionRequest;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;

@Entity
@Table(name = "rental_extensions")
public class RentalExtension {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rental_item_id", nullable = false) private RentalItem item;
    @Column(name = "request_id", nullable = false) private UUID requestId;
    @Column(name = "previous_return_date", nullable = false) private LocalDate previousReturnDate;
    @Column(name = "new_return_date", nullable = false) private LocalDate newReturnDate;
    @Column(name = "additional_price", nullable = false, precision = 23, scale = 2) private BigDecimal additionalPrice;
    @Column(nullable = false, length = 2000) private String reason;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "created_by", nullable = false, length = 120) private String createdBy;

    protected RentalExtension() { }
    public static RentalExtension create(RentalItem item, RentalExtensionRequest request, Instant now, String user) {
        RentalExtension extension = new RentalExtension();
        extension.id = UUID.randomUUID();
        extension.item = item;
        extension.requestId = request.requestId();
        extension.previousReturnDate = item.getExpectedReturnDate();
        extension.newReturnDate = request.newReturnDate();
        extension.additionalPrice = request.additionalPrice().setScale(2);
        extension.reason = request.reason();
        extension.createdAt = now;
        extension.createdBy = user;
        return extension;
    }
    public boolean matches(RentalExtensionRequest request) {
        return newReturnDate.equals(request.newReturnDate()) && additionalPrice.compareTo(request.additionalPrice()) == 0
                && reason.equals(request.reason());
    }
    public UUID getId() { return id; }
    public UUID getRequestId() { return requestId; }
    public LocalDate getPreviousReturnDate() { return previousReturnDate; }
    public LocalDate getNewReturnDate() { return newReturnDate; }
    public BigDecimal getAdditionalPrice() { return additionalPrice; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
    public String getCreatedBy() { return createdBy; }
}
