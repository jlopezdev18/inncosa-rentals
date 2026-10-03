package com.inncosa.rentals.rentals.domain;

import static org.assertj.core.api.Assertions.*;
import com.inncosa.rentals.shared.error.BadRequestException;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

class RentalPriceTest {
    @ParameterizedTest
    @EnumSource(value = PricingType.class, names = {"DAILY", "WEEKLY", "MONTHLY"})
    void multipliesManualQuantityWithoutRounding(PricingType type) {
        assertThat(RentalPrice.calculate(type, new BigDecimal("123.45"), 3)).isEqualByComparingTo("370.35");
    }
    @Test
    void fixedPriceIsTotalForThePeriod() {
        assertThat(RentalPrice.calculate(PricingType.FIXED, new BigDecimal("750.50"), 1))
                .isEqualByComparingTo("750.50");
        assertThatThrownBy(() -> RentalPrice.calculate(PricingType.FIXED, new BigDecimal("750.50"), 2))
                .isInstanceOf(BadRequestException.class);
    }
    @ParameterizedTest
    @CsvSource({"0,1", "-1,1", "1.001,1", "1000000000000,1", "1,0", "1,-1", "1,1000001"})
    void rejectsInvalidPriceAndQuantity(String price, int quantity) {
        assertThatThrownBy(() -> RentalPrice.calculate(PricingType.DAILY, new BigDecimal(price), quantity))
                .isInstanceOf(BadRequestException.class);
    }
    @Test
    void requiresAllCalculationInputs() {
        assertThatThrownBy(() -> RentalPrice.calculate(null, BigDecimal.ONE, 1)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> RentalPrice.calculate(PricingType.DAILY, null, 1)).isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> RentalPrice.calculate(PricingType.DAILY, BigDecimal.ONE, null)).isInstanceOf(BadRequestException.class);
    }
}
