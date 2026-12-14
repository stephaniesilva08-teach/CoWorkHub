package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.business.service.AvailabilityService;
import com.coworkhub.presentation.docs.ApiOkResponse;
import com.coworkhub.presentation.docs.ApiStandardErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/disponibilidad")
@Tag(name = "Disponibilidad", description = "Consulta de salas libres por sede, fecha y rango horario (RF-03)")
@SecurityRequirement(name = "bearerAuth")
@ApiStandardErrors
public class AvailabilityController {

    private final AvailabilityService availabilityService;

    public AvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @GetMapping
    @ApiOkResponse
    @Operation(summary = "Buscar salas libres",
            description = "Devuelve las salas activas de una sede sin cruces en el rango indicado. "
                    + "Acepta filtros opcionales de capacidad minima y equipamientoIds (separados por coma o repetidos)")
    public List<RoomResponse> findAvailable(
            @Parameter(description = "Id de la sede") @RequestParam Long sedeId,
            @Parameter(description = "Fecha ISO yyyy-MM-dd") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @Parameter(description = "Hora ISO HH:mm") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicio,
            @Parameter(description = "Hora ISO HH:mm") @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaFin,
            @Parameter(description = "Capacidad minima de la sala") @RequestParam(required = false) Integer capacidadMinima,
            @Parameter(description = "Ids de equipamiento requeridos") @RequestParam(required = false) Set<Long> equipamientoIds
    ) {
        return availabilityService.findAvailableRooms(
                sedeId,
                fecha,
                horaInicio,
                horaFin,
                capacidadMinima,
                equipamientoIds
        );
    }
}
