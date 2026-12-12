package com.coworkhub.business.dto;

import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;

public record LoginRequest(
        @Schema(description = "Usuario de la cuenta", example = "admin")
        @NotBlank(message = "El usuario es obligatorio")
        String username,

        @Schema(description = "Contrasena en texto plano", example = "admin123")
        @NotBlank(message = "La contrasena es obligatoria")
        String password
) {
}
