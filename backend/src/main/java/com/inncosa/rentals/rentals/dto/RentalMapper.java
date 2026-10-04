package com.inncosa.rentals.rentals.dto;

import com.inncosa.rentals.rentals.domain.Rental;
import org.springframework.stereotype.Component;

@Component
public class RentalMapper {
    public RentalResponse toResponse(Rental rental) {
        return new RentalResponse(rental.getId(), rental.getClient().getId(), rental.getClient().getName(),
                rental.getStatus(), rental.getCurrency(), rental.getSubtotal(),
                rental.getItems().stream().map(item -> new RentalResponse.Item(item.getId(),
                        item.getEquipment().getId(), item.getEquipment().getCode(), item.getEquipment().getName(),
                        item.getPricingType(), item.getUnitPrice(), item.getQuantity(), item.getAgreedPrice(),
                        item.getStartDate(), item.getExpectedReturnDate(), item.getActualReturnDate(), item.getStatus(),
                        item.getCreatedAt(), item.getCreatedBy(), item.getUpdatedAt(), item.getUpdatedBy())).toList(),
                rental.getCreatedAt(), rental.getCreatedBy(), rental.getUpdatedAt(), rental.getUpdatedBy());
    }
}
