package com.coworkhub.business.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalTime;

public record LocationRequest(
        @Schema(description = "Nombre unico de la sede", example = "Sede Centro")
        @NotBlank(message = "El nombre de la sede es obligatorio")
        @Size(max = 120, message = "El nombre no puede superar 120 caracteres")
        String name,

        @Schema(description = "Ciudad", example = "Bogota")
        @NotBlank(message = "La ciudad es obligatoria")
        @Size(max = 80, message = "La ciudad no puede superar 80 caracteres")
        String city,

        @Schema(description = "Direccion", example = "Calle 72 # 10-34")
        @NotBlank(message = "La direccion es obligatoria")
        @Size(max = 200, message = "La direccion no puede superar 200 caracteres")
        String address,

        @Schema(description = "Hora de apertura", example = "07:00:00")
        @NotNull(message = "La hora de apertura es obligatoria")
        LocalTime openingTime,

        @Schema(description = "Hora de cierre, posterior a la apertura", example = "21:00:00")
        @NotNull(message = "La hora de cierre es obligatoria")
        LocalTime closingTime
) {
}
