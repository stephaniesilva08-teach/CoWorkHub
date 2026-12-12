package com.coworkhub.business.dto;

import com.coworkhub.persistence.entity.MemberStatus;

public record MemberResponse(
        Long id,
        String documentNumber,
        String fullName,
        String email,
        MemberStatus status,
        Long membershipPlanId,
        String membershipPlanName,
        String username
) {
}
