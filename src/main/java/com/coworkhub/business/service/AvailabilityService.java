package com.coworkhub.business.service;

import com.coworkhub.business.dto.RoomResponse;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public interface AvailabilityService {

    List<RoomResponse> findAvailableRooms(
            Long sedeId,
            LocalDate fecha,
            LocalTime horaInicio,
            LocalTime horaFin,
            Integer capacidadMinima,
            Set<Long> equipamientoIds
    );
}
