package com.inncosa.rentals.payments.dto;

import com.inncosa.rentals.payments.domain.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;

public record PaymentResponse(UUID id, UUID requestId, BigDecimal amount, PaymentMethod paymentMethod,
        String reference, LocalDate paymentDate, String notes, PaymentStatus status,
        Instant createdAt, String createdBy, Instant voidedAt, String voidedBy, String voidReason) {
    public static PaymentResponse from(Payment payment) {
        return new PaymentResponse(payment.getId(), payment.getRequestId(), payment.getAmount(), payment.getPaymentMethod(),
                payment.getReference(), payment.getPaymentDate(), payment.getNotes(), payment.getStatus(),
                payment.getCreatedAt(), payment.getCreatedBy(), payment.getVoidedAt(), payment.getVoidedBy(), payment.getVoidReason());
    }
}
