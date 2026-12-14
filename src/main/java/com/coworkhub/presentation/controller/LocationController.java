package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.LocationRequest;
import com.coworkhub.business.dto.LocationResponse;
import com.coworkhub.business.service.LocationService;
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
@RequestMapping("/api/sedes")
@Tag(name = "Sedes", description = "Catalogo de sedes del coworking (RF-01)")
@SecurityRequirement(name = "bearerAuth")
@ApiStandardErrors
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping
    @ApiOkResponse
    @Operation(summary = "Listar sedes")
    public List<LocationResponse> findAll() {
        return locationService.findAll();
    }

    @GetMapping("/{id}")
    @ApiOkResponse
    @Operation(summary = "Consultar una sede")
    public LocationResponse findById(@PathVariable Long id) {
        return locationService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @ApiCreatedResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crear sede", description = "Solo ADMIN. La hora de cierre debe ser posterior a la de apertura")
    public LocationResponse create(@Valid @RequestBody LocationRequest request) {
        return locationService.create(request);
    }

    @PutMapping("/{id}")
    @ApiOkResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar sede", description = "Solo ADMIN")
    public LocationResponse update(@PathVariable Long id, @Valid @RequestBody LocationRequest request) {
        return locationService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ApiOkResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Eliminar sede", description = "Solo ADMIN. Falla con RN-12 si tiene salas")
    public void delete(@PathVariable Long id) {
        locationService.delete(id);
    }
}
