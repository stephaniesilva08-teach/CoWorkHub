package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.AdditionalServiceRequest;
import com.coworkhub.business.dto.AdditionalServiceResponse;
import com.coworkhub.business.service.AdditionalServiceCatalogService;
import com.coworkhub.presentation.docs.ApiCreatedResponse;
import com.coworkhub.presentation.docs.ApiOkResponse;
import com.coworkhub.presentation.docs.ApiStandardErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/servicios-adicionales")
@Tag(name = "Servicios adicionales", description = "Catalogo de servicios que se agregan a las reservas (RF-01)")
@SecurityRequirement(name = "bearerAuth")
@ApiStandardErrors
public class AdditionalServiceController {

    private final AdditionalServiceCatalogService additionalServiceCatalogService;

    public AdditionalServiceController(AdditionalServiceCatalogService additionalServiceCatalogService) {
        this.additionalServiceCatalogService = additionalServiceCatalogService;
    }

    @GetMapping
    @ApiOkResponse
    @Operation(summary = "Listar servicios adicionales")
    public List<AdditionalServiceResponse> findAll() {
        return additionalServiceCatalogService.findAll();
    }

    @GetMapping("/{id}")
    @ApiOkResponse
    @Operation(summary = "Consultar un servicio adicional")
    public AdditionalServiceResponse findById(@PathVariable Long id) {
        return additionalServiceCatalogService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @ApiCreatedResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crear servicio adicional", description = "Solo ADMIN. El nombre es unico (RN-11)")
    public AdditionalServiceResponse create(@Valid @RequestBody AdditionalServiceRequest request) {
        return additionalServiceCatalogService.create(request);
    }

    @PutMapping("/{id}")
    @ApiOkResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar servicio adicional", description = "Solo ADMIN")
    public AdditionalServiceResponse update(@PathVariable Long id, @Valid @RequestBody AdditionalServiceRequest request) {
        return additionalServiceCatalogService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ApiOkResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Eliminar servicio adicional", description = "Solo ADMIN. Falla con RN-12 si esta en uso")
    public void delete(@PathVariable Long id) {
        additionalServiceCatalogService.delete(id);
    }
}
