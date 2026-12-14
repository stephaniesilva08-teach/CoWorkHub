package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.EquipmentRequest;
import com.coworkhub.business.dto.EquipmentResponse;
import com.coworkhub.business.service.EquipmentService;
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
@RequestMapping("/api/equipamientos")
@Tag(name = "Equipamientos", description = "Catalogo de equipamiento de salas (RF-01)")
@SecurityRequirement(name = "bearerAuth")
@ApiStandardErrors
public class EquipmentController {

    private final EquipmentService equipmentService;

    public EquipmentController(EquipmentService equipmentService) {
        this.equipmentService = equipmentService;
    }

    @GetMapping
    @ApiOkResponse
    @Operation(summary = "Listar equipamientos")
    public List<EquipmentResponse> findAll() {
        return equipmentService.findAll();
    }

    @GetMapping("/{id}")
    @ApiOkResponse
    @Operation(summary = "Consultar un equipamiento")
    public EquipmentResponse findById(@PathVariable Long id) {
        return equipmentService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @ApiCreatedResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crear equipamiento", description = "Solo ADMIN. El nombre es unico (RN-11)")
    public EquipmentResponse create(@Valid @RequestBody EquipmentRequest request) {
        return equipmentService.create(request);
    }

    @PutMapping("/{id}")
    @ApiOkResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar equipamiento", description = "Solo ADMIN")
    public EquipmentResponse update(@PathVariable Long id, @Valid @RequestBody EquipmentRequest request) {
        return equipmentService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ApiOkResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Eliminar equipamiento", description = "Solo ADMIN. Falla con RN-12 si esta asignado a una sala")
    public void delete(@PathVariable Long id) {
        equipmentService.delete(id);
    }
}
