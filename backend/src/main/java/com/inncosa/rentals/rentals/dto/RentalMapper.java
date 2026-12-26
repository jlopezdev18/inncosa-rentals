package com.inncosa.rentals.rentals.dto;

import com.inncosa.rentals.rentals.domain.Rental;
import com.inncosa.rentals.payments.dto.PaymentResponse;
import java.math.BigDecimal;
import org.springframework.stereotype.Component;

@Component
public class RentalMapper {
    public RentalResponse toResponse(Rental rental) {
        return new RentalResponse(rental.getId(), rental.getClient().getId(), rental.getClient().getName(),
                rental.getStatus(), rental.getCurrency(), rental.getSubtotal(),
                rental.getSubtotal(), rental.getExtensionTotal(), new BigDecimal("0.00"), rental.getGrandTotal(),
                rental.getTotalPaid(), rental.getPendingBalance(), rental.getFinancialStatus(),
                rental.getPayments().stream().map(PaymentResponse::from).toList(),
                rental.getItems().stream().map(item -> new RentalResponse.Item(item.getId(),
                        item.getEquipment().getId(), item.getEquipment().getCode(), item.getEquipment().getName(),
                        item.getPricingType(), item.getUnitPrice(), item.getQuantity(), item.getAgreedPrice(),
                        item.getStartDate(), item.getExpectedReturnDate(), item.getActualReturnDate(), item.getStatus(),
                        item.getExtensions().stream().map(RentalExtensionResponse::from).toList(),
                        item.getCreatedAt(), item.getCreatedBy(), item.getUpdatedAt(), item.getUpdatedBy())).toList(),
                rental.getCreatedAt(), rental.getCreatedBy(), rental.getUpdatedAt(), rental.getUpdatedBy(),
                rental.getCancelledAt(), rental.getCancelledBy(), rental.getCancellationReason());
    }
}
