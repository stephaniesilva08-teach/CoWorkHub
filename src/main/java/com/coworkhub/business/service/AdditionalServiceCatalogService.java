package com.coworkhub.business.service;

import com.coworkhub.business.dto.AdditionalServiceRequest;
import com.coworkhub.business.dto.AdditionalServiceResponse;
import java.util.List;

public interface AdditionalServiceCatalogService {

    List<AdditionalServiceResponse> findAll();

    AdditionalServiceResponse findById(Long id);

    AdditionalServiceResponse create(AdditionalServiceRequest request);

    AdditionalServiceResponse update(Long id, AdditionalServiceRequest request);

    void delete(Long id);
}
