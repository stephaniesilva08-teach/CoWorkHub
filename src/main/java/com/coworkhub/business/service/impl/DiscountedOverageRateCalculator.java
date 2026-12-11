package com.coworkhub.business.service.impl;

import com.coworkhub.business.service.OverageRateCalculator;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

/**
 * Calculo principal de horas excedentes con descuento del plan (RN-07).
 */
@Service("discountedOverage")
@Primary
public class DiscountedOverageRateCalculator implements OverageRateCalculator {

    private static final BigDecimal ONE_HUNDRED = new BigDecimal("100");

    @Override
    public BigDecimal calculateOverageCost(BigDecimal hourlyRate, BigDecimal overageHours, BigDecimal overageDiscountPercent) {
        if (overageHours.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal discountRatio = overageDiscountPercent.divide(ONE_HUNDRED, 4, RoundingMode.HALF_UP);
        BigDecimal factor = BigDecimal.ONE.subtract(discountRatio);
        return hourlyRate.multiply(factor).multiply(overageHours).setScale(2, RoundingMode.HALF_UP);
    }
}
