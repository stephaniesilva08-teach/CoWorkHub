package com.coworkhub.business.service;

import java.math.BigDecimal;

/**
 * Estrategia para calcular el costo de las horas excedentes de una reserva.
 */
public interface OverageRateCalculator {

    /**
     * Calcula el costo de horas excedentes aplicando las reglas del plan.
     */
    BigDecimal calculateOverageCost(BigDecimal hourlyRate, BigDecimal overageHours, BigDecimal overageDiscountPercent);
}
