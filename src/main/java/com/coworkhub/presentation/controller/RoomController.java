package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.RoomRequest;
import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.business.service.RoomService;
import com.coworkhub.presentation.docs.ApiCreatedResponse;
import com.coworkhub.presentation.docs.ApiOkResponse;
import com.coworkhub.presentation.docs.ApiStandardErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/salas")
@Tag(name = "Salas", description = "Catalogo de salas y su equipamiento (RF-01)")
@SecurityRequirement(name = "bearerAuth")
@ApiStandardErrors
public class RoomController {

    private final RoomService roomService;

    public RoomController(RoomService roomService) {
        this.roomService = roomService;
    }

    @GetMapping
    @ApiOkResponse
    @Operation(summary = "Listar salas", description = "Acepta ?sedeId= para filtrar por sede")
    public List<RoomResponse> findAll(
            @Parameter(description = "Id de la sede") @RequestParam(required = false) Long sedeId
    ) {
        return roomService.findAll(sedeId);
    }

    @GetMapping("/{id}")
    @ApiOkResponse
    @Operation(summary = "Consultar una sala")
    public RoomResponse findById(@PathVariable Long id) {
        return roomService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @ApiCreatedResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crear sala", description = "Solo ADMIN. El nombre es unico dentro de la sede (RN-11)")
    public RoomResponse create(@Valid @RequestBody RoomRequest request) {
        return roomService.create(request);
    }

    @PutMapping("/{id}")
    @ApiOkResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar sala", description = "Solo ADMIN")
    public RoomResponse update(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return roomService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ApiOkResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Eliminar sala", description = "Solo ADMIN. Falla con RN-12 si tiene reservas")
    public void delete(@PathVariable Long id) {
        roomService.delete(id);
    }
}
