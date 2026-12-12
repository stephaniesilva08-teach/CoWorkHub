package com.coworkhub.business.dto;

import com.coworkhub.persistence.entity.RoomType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.util.Set;

public record RoomRequest(
        @Schema(description = "Nombre de la sala, unico dentro de la sede", example = "Sala Andromeda")
        @NotBlank(message = "El nombre de la sala es obligatorio")
        @Size(max = 120, message = "El nombre no puede superar 120 caracteres")
        String name,

        @Schema(description = "Tipo de sala", example = "MEETING_ROOM")
        @NotNull(message = "El tipo de sala es obligatorio")
        RoomType type,

        @Schema(description = "Capacidad maxima", example = "12")
        @NotNull(message = "La capacidad es obligatoria")
        @Min(value = 1, message = "La capacidad debe ser al menos 1")
        Integer capacity,

        @Schema(description = "Tarifa por hora", example = "50.00")
        @NotNull(message = "La tarifa por hora es obligatoria")
        @DecimalMin(value = "0.00", message = "La tarifa por hora no puede ser negativa")
        BigDecimal hourlyRate,

        @Schema(description = "Indica si la sala se puede reservar", example = "true")
        @NotNull(message = "El estado activo es obligatorio")
        Boolean active,

        @Schema(description = "Id de la sede", example = "1")
        @NotNull(message = "La sede es obligatoria")
        Long locationId,

        @Schema(description = "Ids de equipamiento", example = "[1,2]")
        Set<@NotNull(message = "Cada id de equipamiento debe ser valido") Long> equipmentIds
) {
}
