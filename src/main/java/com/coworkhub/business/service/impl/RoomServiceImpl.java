package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.RoomRequest;
import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.service.RoomService;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.EquipmentRepository;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final LocationRepository locationRepository;
    private final EquipmentRepository equipmentRepository;
    private final BookingRepository bookingRepository;

    public RoomServiceImpl(
            RoomRepository roomRepository,
            LocationRepository locationRepository,
            EquipmentRepository equipmentRepository,
            BookingRepository bookingRepository
    ) {
        this.roomRepository = roomRepository;
        this.locationRepository = locationRepository;
        this.equipmentRepository = equipmentRepository;
        this.bookingRepository = bookingRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<RoomResponse> findAll(Long sedeId) {
        List<Room> rooms = (sedeId != null)
                ? roomRepository.findByLocationIdWithDetails(sedeId)
                : roomRepository.findAllWithDetails();
        return rooms.stream().map(DtoMapper::toRoomResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RoomResponse findById(Long id) {
        return roomRepository.findByIdWithDetails(id)
                .map(DtoMapper::toRoomResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Sala no encontrada con id: " + id));
    }

    @Override
    @Transactional
    public RoomResponse create(RoomRequest request) {
        Location location = locationRepository.findById(request.locationId())
                .orElseThrow(() -> new ResourceNotFoundException("Sede no encontrada con id: " + request.locationId()));
        String trimmedName = request.name().trim();
        if (roomRepository.existsByLocationIdAndNameIgnoreCase(location.getId(), trimmedName)) {
            throw new BusinessRuleException("RN-11", "Ya existe una sala con ese nombre en la sede seleccionada");
        }
        Room room = new Room(
                trimmedName,
                request.type(),
                request.capacity(),
                request.hourlyRate(),
                request.active(),
                location
        );
        room.setEquipment(resolveEquipment(request.equipmentIds()));
        Room saved = roomRepository.save(room);
        return DtoMapper.toRoomResponse(saved);
    }

    @Override
    @Transactional
    public RoomResponse update(Long id, RoomRequest request) {
        Room room = roomRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sala no encontrada con id: " + id));
        Location location = locationRepository.findById(request.locationId())
                .orElseThrow(() -> new ResourceNotFoundException("Sede no encontrada con id: " + request.locationId()));
        String trimmedName = request.name().trim();
        if (roomRepository.existsByLocationIdAndNameIgnoreCaseAndIdNot(location.getId(), trimmedName, id)) {
            throw new BusinessRuleException("RN-11", "Ya existe una sala con ese nombre en la sede seleccionada");
        }
        room.setName(trimmedName);
        room.setType(request.type());
        room.setCapacity(request.capacity());
        room.setHourlyRate(request.hourlyRate());
        room.setActive(request.active());
        room.setLocation(location);
        room.setEquipment(resolveEquipment(request.equipmentIds()));
        return DtoMapper.toRoomResponse(roomRepository.save(room));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sala no encontrada con id: " + id));
        if (bookingRepository.existsByRoomId(id)) {
            throw new BusinessRuleException("RN-12", "No se puede eliminar una sala que tiene reservas asociadas");
        }
        roomRepository.delete(room);
    }

    private Set<Equipment> resolveEquipment(Set<Long> equipmentIds) {
        if (equipmentIds == null || equipmentIds.isEmpty()) {
            return new HashSet<>();
        }
        List<Equipment> found = equipmentRepository.findAllById(equipmentIds);
        if (found.size() != equipmentIds.size()) {
            throw new ResourceNotFoundException("Alguno de los equipamientos indicados no existe");
        }
        return new HashSet<>(found);
    }
}
