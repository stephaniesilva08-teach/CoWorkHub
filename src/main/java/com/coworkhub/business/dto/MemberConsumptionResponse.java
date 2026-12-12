package com.coworkhub.business.dto;

import java.math.BigDecimal;

public record MemberConsumptionResponse(
        Long memberId,
        String memberName,
        String planName,
        String month,
        BigDecimal includedHours,
        BigDecimal usedHours,
        BigDecimal remainingHours,
        BigDecimal overageHours
) {
}
