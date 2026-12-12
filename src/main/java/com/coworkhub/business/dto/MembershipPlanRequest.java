package com.coworkhub.business.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

public record MembershipPlanRequest(
        @Schema(description = "Nombre unico del plan", example = "Plan Basico")
        @NotBlank(message = "El nombre del plan es obligatorio")
        @Size(max = 100, message = "El nombre no puede superar 100 caracteres")
        String name,

        @Schema(description = "Horas incluidas por mes", example = "10")
        @NotNull(message = "Las horas incluidas por mes son obligatorias")
        @Min(value = 0, message = "Las horas incluidas no pueden ser negativas")
        Integer includedHoursPerMonth,

        @Schema(description = "Descuento porcentual sobre horas excedentes", example = "10.00")
        @NotNull(message = "El descuento por excedente es obligatorio")
        @DecimalMin(value = "0.00", message = "El descuento minimo es 0%")
        @DecimalMax(value = "100.00", message = "El descuento maximo es 100%")
        BigDecimal overageDiscount,

        @Schema(description = "Maximo de reservas activas futuras", example = "2")
        @NotNull(message = "El maximo de reservas activas es obligatorio")
        @Min(value = 0, message = "El maximo de reservas activas no puede ser negativo")
        Integer maxActiveBookings
) {
}
