package com.inncosa.rentals.rentals.dto;

import com.inncosa.rentals.rentals.domain.PricingType;
import com.inncosa.rentals.rentals.domain.RentalStatus;
import com.inncosa.rentals.payments.domain.FinancialStatus;
import com.inncosa.rentals.payments.dto.PaymentResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record RentalResponse(UUID id, UUID clientId, String clientName, RentalStatus status,
        String currency, BigDecimal subtotal, BigDecimal rentalSubtotal, BigDecimal extensionTotal,
        BigDecimal additionalCharges, BigDecimal grandTotal, BigDecimal totalPaid, BigDecimal pendingBalance,
        FinancialStatus financialStatus, List<PaymentResponse> payments, List<Item> items,
        Instant createdAt, String createdBy, Instant updatedAt, String updatedBy,
        Instant cancelledAt, String cancelledBy, String cancellationReason) {
    public record Item(UUID id, UUID equipmentId, String equipmentCode, String equipmentName,
            PricingType pricingType, BigDecimal unitPrice, int quantity, BigDecimal agreedPrice,
            LocalDate startDate, LocalDate expectedReturnDate, LocalDate actualReturnDate, RentalStatus status,
            List<RentalExtensionResponse> extensions, Instant createdAt, String createdBy, Instant updatedAt, String updatedBy) { }
}
