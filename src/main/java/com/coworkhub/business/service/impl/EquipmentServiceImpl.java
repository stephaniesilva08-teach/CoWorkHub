package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.EquipmentRequest;
import com.coworkhub.business.dto.EquipmentResponse;
import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.service.EquipmentService;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.repository.EquipmentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EquipmentServiceImpl implements EquipmentService {

    private final EquipmentRepository equipmentRepository;

    public EquipmentServiceImpl(EquipmentRepository equipmentRepository) {
        this.equipmentRepository = equipmentRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EquipmentResponse> findAll() {
        return equipmentRepository.findAll().stream()
                .map(DtoMapper::toEquipmentResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EquipmentResponse findById(Long id) {
        return equipmentRepository.findById(id)
                .map(DtoMapper::toEquipmentResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Equipamiento no encontrado con id: " + id));
    }

    @Override
    @Transactional
    public EquipmentResponse create(EquipmentRequest request) {
        String trimmed = request.name().trim();
        if (equipmentRepository.existsByNameIgnoreCase(trimmed)) {
            throw new BusinessRuleException("RN-11", "Ya existe un equipamiento con ese nombre");
        }
        return DtoMapper.toEquipmentResponse(equipmentRepository.save(new Equipment(trimmed)));
    }

    @Override
    @Transactional
    public EquipmentResponse update(Long id, EquipmentRequest request) {
        Equipment equipment = equipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Equipamiento no encontrado con id: " + id));
        String trimmed = request.name().trim();
        if (equipmentRepository.existsByNameIgnoreCaseAndIdNot(trimmed, id)) {
            throw new BusinessRuleException("RN-11", "Ya existe un equipamiento con ese nombre");
        }
        equipment.setName(trimmed);
        return DtoMapper.toEquipmentResponse(equipmentRepository.save(equipment));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Equipment equipment = equipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Equipamiento no encontrado con id: " + id));
        if (equipmentRepository.isUsedInAnyRoom(id)) {
            throw new BusinessRuleException("RN-12", "No se puede eliminar un equipamiento asignado a una sala");
        }
        equipmentRepository.delete(equipment);
    }
}
