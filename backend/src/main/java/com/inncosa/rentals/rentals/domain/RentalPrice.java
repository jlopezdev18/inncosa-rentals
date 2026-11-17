package com.inncosa.rentals.rentals.domain;

import com.inncosa.rentals.shared.error.BadRequestException;
import java.math.BigDecimal;
import java.math.RoundingMode;

public final class RentalPrice {
    private RentalPrice() { }

    public static BigDecimal calculate(PricingType type, BigDecimal unitPrice, Integer quantity) {
        if (type == null || unitPrice == null || unitPrice.signum() <= 0
                || unitPrice.compareTo(new BigDecimal("1000000000000")) >= 0
                || unitPrice.stripTrailingZeros().scale() > 2
                || quantity == null || quantity < 1 || quantity > 1_000_000) {
            throw new BadRequestException("Modalidad, tarifa positiva con hasta dos decimales y cantidad entera válida son obligatorias");
        }
        if (type == PricingType.FIXED && quantity != 1) {
            throw new BadRequestException("La modalidad fija requiere cantidad 1");
        }
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.UNNECESSARY);
    }

    /** Validates a rental value entered as a total. */
    public static BigDecimal requireTotal(BigDecimal total) {
        if (total == null || total.signum() <= 0 || total.compareTo(new BigDecimal("1000000000000")) >= 0
                || total.stripTrailingZeros().scale() > 2) {
            throw new BadRequestException("El valor de la renta debe ser positivo y con hasta dos decimales");
        }
        return total.setScale(2, RoundingMode.UNNECESSARY);
    }
}
