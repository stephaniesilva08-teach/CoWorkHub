package com.coworkhub.business.service.impl;

import com.coworkhub.business.service.OverageRateCalculator;
import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

/**
 * Calculo alternativo sin descuento por excedente.
 */
@Service("standardOverage")
public class StandardOverageRateCalculator implements OverageRateCalculator {

    @Override
    public BigDecimal calculateOverageCost(BigDecimal hourlyRate, BigDecimal overageHours, BigDecimal overageDiscountPercent) {
        if (overageHours.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return hourlyRate.multiply(overageHours).setScale(2, RoundingMode.HALF_UP);
    }
}
