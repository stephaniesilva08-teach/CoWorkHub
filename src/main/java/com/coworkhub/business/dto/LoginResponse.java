package com.coworkhub.business.dto;

import com.coworkhub.persistence.entity.Role;

public record LoginResponse(
        String token,
        String type,
        long expiresInSeconds,
        String username,
        Role role,
        Long miembroId
) {
}
