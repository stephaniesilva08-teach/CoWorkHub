package com.coworkhub.business.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;

public record BookingCreateRequest(
        @Schema(description = "Id de la sala", example = "1")
        @NotNull(message = "La sala es obligatoria")
        Long roomId,

        @Schema(description = "Id del miembro; un MEMBER puede omitirlo y se usa el suyo", example = "1")
        Long memberId,

        @Schema(description = "Inicio ISO local, multiplo de 30 minutos y con al menos 1 hora de anticipacion", example = "2030-06-03T10:00:00")
        @NotNull(message = "La fecha y hora de inicio es obligatoria")
        LocalDateTime startTime,

        @Schema(description = "Fin ISO local, mismo dia y maximo 8 horas despues", example = "2030-06-03T12:00:00")
        @NotNull(message = "La fecha y hora de fin es obligatoria")
        LocalDateTime endTime,

        @Schema(description = "Cantidad de asistentes", example = "4")
        @NotNull(message = "La cantidad de asistentes es obligatoria")
        @Min(value = 1, message = "Debe haber al menos 1 asistente")
        Integer attendees,

        @Schema(description = "Servicios adicionales opcionales")
        List<@NotNull(message = "Cada servicio de la reserva debe ser valido") @Valid BookingServiceItemRequest> services
) {
}
