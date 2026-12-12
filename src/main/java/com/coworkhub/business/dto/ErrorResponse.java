package com.coworkhub.business.dto;

import java.time.Instant;

/**
 * Formato uniforme de respuesta de error para toda la API.
 */
public record ErrorResponse(
        String error,
        String codigo,
        Instant timestamp
) {
}
