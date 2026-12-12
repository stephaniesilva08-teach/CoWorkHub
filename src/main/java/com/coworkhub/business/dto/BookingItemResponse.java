package com.coworkhub.business.dto;

import java.math.BigDecimal;

public record BookingItemResponse(
        Long serviceId,
        String serviceName,
        Integer quantity,
        BigDecimal appliedUnitPrice,
        BigDecimal subtotal
) {
}
