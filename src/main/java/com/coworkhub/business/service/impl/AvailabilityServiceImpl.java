package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.business.exception.BadRequestException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.service.AvailabilityService;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AvailabilityServiceImpl implements AvailabilityService {

    private static final List<BookingStatus> ACTIVE_STATUSES =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);

    private final LocationRepository locationRepository;
    private final RoomRepository roomRepository;
    private final BookingRepository bookingRepository;

    public AvailabilityServiceImpl(
            LocationRepository locationRepository,
            RoomRepository roomRepository,
            BookingRepository bookingRepository
    ) {
        this.locationRepository = locationRepository;
        this.roomRepository = roomRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomResponse> findAvailableRooms(
            Long sedeId,
            LocalDate fecha,
            LocalTime horaInicio,
            LocalTime horaFin,
            Integer capacidadMinima,
            Set<Long> equipamientoIds
    ) {
        if (!horaFin.isAfter(horaInicio)) {
            throw new BadRequestException("La hora de fin debe ser posterior a la hora de inicio");
        }
        Location location = locationRepository.findById(sedeId)
                .orElseThrow(() -> new ResourceNotFoundException("Sede no encontrada con id: " + sedeId));

        if (horaInicio.isBefore(location.getOpeningTime()) || horaFin.isAfter(location.getClosingTime())) {
            return List.of();
        }

        LocalDateTime startTime = LocalDateTime.of(fecha, horaInicio);
        LocalDateTime endTime = LocalDateTime.of(fecha, horaFin);

        Set<Long> occupiedRoomIds = new HashSet<>(
                bookingRepository.findOccupiedRoomIds(sedeId, ACTIVE_STATUSES, startTime, endTime)
        );
        List<Room> candidates = roomRepository.findActiveByLocationAndMinCapacity(sedeId, capacidadMinima);

        return candidates.stream()
                .filter(room -> !occupiedRoomIds.contains(room.getId()))
                .filter(room -> hasRequiredEquipment(room, equipamientoIds))
                .map(DtoMapper::toRoomResponse)
                .toList();
    }

    private boolean hasRequiredEquipment(Room room, Set<Long> requiredIds) {
        if (requiredIds == null || requiredIds.isEmpty()) {
            return true;
        }
        Set<Long> roomEquipmentIds = room.getEquipment().stream()
                .map(Equipment::getId)
                .collect(Collectors.toSet());
        return roomEquipmentIds.containsAll(requiredIds);
    }
}
