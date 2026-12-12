package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.LocationRequest;
import com.coworkhub.business.dto.LocationResponse;
import com.coworkhub.business.exception.BadRequestException;
import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.service.LocationService;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LocationServiceImpl implements LocationService {

    private final LocationRepository locationRepository;
    private final RoomRepository roomRepository;

    public LocationServiceImpl(LocationRepository locationRepository, RoomRepository roomRepository) {
        this.locationRepository = locationRepository;
        this.roomRepository = roomRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<LocationResponse> findAll() {
        return locationRepository.findAll().stream()
                .map(DtoMapper::toLocationResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LocationResponse findById(Long id) {
        return locationRepository.findById(id)
                .map(DtoMapper::toLocationResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Sede no encontrada con id: " + id));
    }

    @Override
    @Transactional
    public LocationResponse create(LocationRequest request) {
        validateSchedule(request);
        if (locationRepository.existsByNameIgnoreCase(request.name().trim())) {
            throw new BusinessRuleException("RN-11", "Ya existe una sede con ese nombre");
        }
        Location location = new Location(
                request.name().trim(),
                request.city().trim(),
                request.address().trim(),
                request.openingTime(),
                request.closingTime()
        );
        return DtoMapper.toLocationResponse(locationRepository.save(location));
    }

    @Override
    @Transactional
    public LocationResponse update(Long id, LocationRequest request) {
        validateSchedule(request);
        Location location = locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sede no encontrada con id: " + id));
        if (locationRepository.existsByNameIgnoreCaseAndIdNot(request.name().trim(), id)) {
            throw new BusinessRuleException("RN-11", "Ya existe una sede con ese nombre");
        }
        location.setName(request.name().trim());
        location.setCity(request.city().trim());
        location.setAddress(request.address().trim());
        location.setOpeningTime(request.openingTime());
        location.setClosingTime(request.closingTime());
        return DtoMapper.toLocationResponse(locationRepository.save(location));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Location location = locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sede no encontrada con id: " + id));
        if (roomRepository.existsByLocationId(id)) {
            throw new BusinessRuleException("RN-12", "No se puede eliminar una sede que tiene salas asociadas");
        }
        locationRepository.delete(location);
    }

    private void validateSchedule(LocationRequest request) {
        if (!request.closingTime().isAfter(request.openingTime())) {
            throw new BadRequestException("La hora de cierre debe ser posterior a la hora de apertura");
        }
    }
}
