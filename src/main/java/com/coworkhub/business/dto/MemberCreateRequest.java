package com.coworkhub.business.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record MemberCreateRequest(
        @Schema(description = "Documento unico del miembro", example = "1001001006")
        @NotBlank(message = "El numero de documento es obligatorio")
        @Size(max = 40, message = "El documento no puede superar 40 caracteres")
        String documentNumber,

        @Schema(description = "Nombre completo", example = "Ana Gomez")
        @NotBlank(message = "El nombre completo es obligatorio")
        @Size(max = 120, message = "El nombre completo no puede superar 120 caracteres")
        String fullName,

        @Schema(description = "Email unico", example = "ana.gomez@coworkhub.com")
        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El formato del email es invalido")
        @Size(max = 120, message = "El email no puede superar 120 caracteres")
        String email,

        @Schema(description = "Id del plan de membresia", example = "1")
        @NotNull(message = "El plan de membresia es obligatorio")
        Long membershipPlanId,

        @Schema(description = "Usuario de la nueva cuenta MEMBER", example = "ana")
        @NotBlank(message = "El nombre de usuario es obligatorio")
        @Size(min = 3, max = 60, message = "El usuario debe tener entre 3 y 60 caracteres")
        String username,

        @Schema(description = "Contrasena de la nueva cuenta", example = "ana123")
        @NotBlank(message = "La contrasena es obligatoria")
        @Size(min = 6, max = 100, message = "La contrasena debe tener al menos 6 caracteres")
        String password
) {
}
