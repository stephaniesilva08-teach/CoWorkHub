package com.coworkhub.business.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record MemberUpdateRequest(
        @Schema(description = "Nombre completo", example = "Ana Gomez Ruiz")
        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 120, message = "El nombre completo no puede superar 120 caracteres")
        String fullName,

        @Schema(description = "Email unico", example = "ana.gomez@coworkhub.com")
        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El formato del email es invalido")
        @Size(max = 120, message = "El email no puede superar 120 caracteres")
        String email,

        @Schema(description = "Id del nuevo plan", example = "2")
        @NotNull(message = "El plan de membresia es obligatorio")
        Long membershipPlanId
) {
}
