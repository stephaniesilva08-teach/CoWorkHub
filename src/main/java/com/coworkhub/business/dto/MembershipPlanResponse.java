package com.coworkhub.business.dto;

import java.math.BigDecimal;

public record MembershipPlanResponse(
        Long id,
        String name,
        Integer includedHoursPerMonth,
        BigDecimal overageDiscount,
        Integer maxActiveBookings
) {
}
