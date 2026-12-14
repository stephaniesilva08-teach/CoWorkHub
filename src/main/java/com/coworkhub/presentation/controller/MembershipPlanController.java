package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.MembershipPlanRequest;
import com.coworkhub.business.dto.MembershipPlanResponse;
import com.coworkhub.business.service.MembershipPlanService;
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
@RequestMapping("/api/planes")
@Tag(name = "Planes de membresia", description = "Catalogo de planes con horas, descuento y maximo de reservas (RF-01)")
@SecurityRequirement(name = "bearerAuth")
@ApiStandardErrors
public class MembershipPlanController {

    private final MembershipPlanService membershipPlanService;

    public MembershipPlanController(MembershipPlanService membershipPlanService) {
        this.membershipPlanService = membershipPlanService;
    }

    @GetMapping
    @ApiOkResponse
    @Operation(summary = "Listar planes")
    public List<MembershipPlanResponse> findAll() {
        return membershipPlanService.findAll();
    }

    @GetMapping("/{id}")
    @ApiOkResponse
    @Operation(summary = "Consultar un plan")
    public MembershipPlanResponse findById(@PathVariable Long id) {
        return membershipPlanService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @ApiCreatedResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crear plan", description = "Solo ADMIN. El nombre es unico (RN-11)")
    public MembershipPlanResponse create(@Valid @RequestBody MembershipPlanRequest request) {
        return membershipPlanService.create(request);
    }

    @PutMapping("/{id}")
    @ApiOkResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualizar plan", description = "Solo ADMIN")
    public MembershipPlanResponse update(@PathVariable Long id, @Valid @RequestBody MembershipPlanRequest request) {
        return membershipPlanService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ApiOkResponse
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Eliminar plan", description = "Solo ADMIN. Falla con RN-12 si tiene miembros")
    public void delete(@PathVariable Long id) {
        membershipPlanService.delete(id);
    }
}
