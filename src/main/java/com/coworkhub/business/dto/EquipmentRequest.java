package com.coworkhub.business.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record EquipmentRequest(
        @Schema(description = "Nombre unico del equipamiento", example = "Proyector 4K")
        @NotBlank(message = "El nombre del equipamiento es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String name
) {
}
