package com.coworkhub.business.dto;

import com.coworkhub.persistence.entity.Role;

public record UserProfileResponse(
        String username,
        Role role,
        Long miembroId
) {
}
