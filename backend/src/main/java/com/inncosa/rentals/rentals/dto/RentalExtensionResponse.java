package com.inncosa.rentals.rentals.dto;

import com.inncosa.rentals.rentals.domain.RentalExtension;
import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;

public record RentalExtensionResponse(UUID id, UUID requestId, LocalDate previousReturnDate, LocalDate newReturnDate,
        BigDecimal additionalPrice, String reason, Instant createdAt, String createdBy) {
    public static RentalExtensionResponse from(RentalExtension extension) {
        return new RentalExtensionResponse(extension.getId(), extension.getRequestId(), extension.getPreviousReturnDate(),
                extension.getNewReturnDate(), extension.getAdditionalPrice(), extension.getReason(), extension.getCreatedAt(), extension.getCreatedBy());
    }
}
