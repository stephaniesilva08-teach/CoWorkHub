package com.coworkhub.business.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

public record AdditionalServiceRequest(
        @Schema(description = "Nombre unico del servicio", example = "Catering Ejecutivo")
        @NotBlank(message = "El nombre del servicio es obligatorio")
        @Size(max = 120, message = "El nombre no puede superar 120 caracteres")
        String name,

        @Schema(description = "Precio unitario", example = "25.00")
        @NotNull(message = "El precio unitario es obligatorio")
        @DecimalMin(value = "0.00", message = "El precio unitario no puede ser negativo")
        BigDecimal unitPrice
) {
}
