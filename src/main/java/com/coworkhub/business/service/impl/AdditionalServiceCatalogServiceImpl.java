package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.AdditionalServiceRequest;
import com.coworkhub.business.dto.AdditionalServiceResponse;
import com.coworkhub.business.exception.BusinessRuleException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.service.AdditionalServiceCatalogService;
import com.coworkhub.persistence.entity.AdditionalService;
import com.coworkhub.persistence.repository.AdditionalServiceRepository;
import com.coworkhub.persistence.repository.BookingItemRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdditionalServiceCatalogServiceImpl implements AdditionalServiceCatalogService {

    private final AdditionalServiceRepository additionalServiceRepository;
    private final BookingItemRepository bookingItemRepository;

    public AdditionalServiceCatalogServiceImpl(
            AdditionalServiceRepository additionalServiceRepository,
            BookingItemRepository bookingItemRepository
    ) {
        this.additionalServiceRepository = additionalServiceRepository;
        this.bookingItemRepository = bookingItemRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdditionalServiceResponse> findAll() {
        return additionalServiceRepository.findAll().stream()
                .map(DtoMapper::toAdditionalServiceResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AdditionalServiceResponse findById(Long id) {
        return additionalServiceRepository.findById(id)
                .map(DtoMapper::toAdditionalServiceResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Servicio adicional no encontrado con id: " + id));
    }

    @Override
    @Transactional
    public AdditionalServiceResponse create(AdditionalServiceRequest request) {
        String trimmed = request.name().trim();
        if (additionalServiceRepository.existsByNameIgnoreCase(trimmed)) {
            throw new BusinessRuleException("RN-11", "Ya existe un servicio adicional con ese nombre");
        }
        AdditionalService service = new AdditionalService(trimmed, request.unitPrice());
        return DtoMapper.toAdditionalServiceResponse(additionalServiceRepository.save(service));
    }

    @Override
    @Transactional
    public AdditionalServiceResponse update(Long id, AdditionalServiceRequest request) {
        AdditionalService service = additionalServiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Servicio adicional no encontrado con id: " + id));
        String trimmed = request.name().trim();
        if (additionalServiceRepository.existsByNameIgnoreCaseAndIdNot(trimmed, id)) {
            throw new BusinessRuleException("RN-11", "Ya existe un servicio adicional con ese nombre");
        }
        service.setName(trimmed);
        service.setUnitPrice(request.unitPrice());
        return DtoMapper.toAdditionalServiceResponse(additionalServiceRepository.save(service));
    }

    @Override
    @Transactional
    public void delete(Long id) {
        AdditionalService service = additionalServiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Servicio adicional no encontrado con id: " + id));
        if (bookingItemRepository.existsByAdditionalServiceId(id)) {
            throw new BusinessRuleException("RN-12", "No se puede eliminar un servicio utilizado en reservas");
        }
        additionalServiceRepository.delete(service);
    }
}
