package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.MemberConsumptionResponse;
import com.coworkhub.business.dto.MemberCreateRequest;
import com.coworkhub.business.dto.MemberResponse;
import com.coworkhub.business.dto.MemberUpdateRequest;
import com.coworkhub.business.exception.BadRequestException;
import com.coworkhub.business.service.MemberService;
import com.coworkhub.persistence.entity.MemberStatus;
import com.coworkhub.presentation.docs.ApiCreatedResponse;
import com.coworkhub.presentation.docs.ApiOkResponse;
import com.coworkhub.presentation.docs.ApiStandardErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/miembros")
@Tag(name = "Miembros", description = "Registro, mantenimiento y consumo mensual de miembros (RF-02 y RF-10)")
@SecurityRequirement(name = "bearerAuth")
@ApiStandardErrors
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping
    @ApiOkResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Listar miembros", description = "Solo ADMIN y RECEPTIONIST. Filtros opcionales por nombre y estado")
    public List<MemberResponse> findAll(
            @Parameter(description = "Coincidencia parcial por nombre") @RequestParam(required = false) String nombre,
            @Parameter(description = "ACTIVE o SUSPENDED") @RequestParam(required = false) MemberStatus estado
    ) {
        return memberService.findAll(nombre, estado);
    }

    @GetMapping("/{id}")
    @ApiOkResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or @authorizationService.isOwnMember(authentication, #id)")
    @Operation(summary = "Consultar un miembro", description = "Un MEMBER solo puede consultar su propio id")
    public MemberResponse findById(@PathVariable Long id) {
        return memberService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @ApiCreatedResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Registrar miembro", description = "Crea el Member y su UserAccount MEMBER en una sola operacion (RF-02)")
    public MemberResponse create(@Valid @RequestBody MemberCreateRequest request) {
        return memberService.create(request);
    }

    @PutMapping("/{id}")
    @ApiOkResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Actualizar miembro", description = "Actualiza nombre, email y plan")
    public MemberResponse update(@PathVariable Long id, @Valid @RequestBody MemberUpdateRequest request) {
        return memberService.update(id, request);
    }

    @PatchMapping("/{id}/suspender")
    @ApiOkResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Suspender miembro")
    public MemberResponse suspend(@PathVariable Long id) {
        return memberService.suspend(id);
    }

    @PatchMapping("/{id}/activar")
    @ApiOkResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Reactivar miembro")
    public MemberResponse activate(@PathVariable Long id) {
        return memberService.activate(id);
    }

    @DeleteMapping("/{id}")
    @ApiOkResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Eliminar miembro", description = "Falla con RN-12 si tiene reservas")
    public void delete(@PathVariable Long id) {
        memberService.delete(id);
    }

    @GetMapping("/{id}/consumo")
    @ApiOkResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or @authorizationService.isOwnMember(authentication, #id)")
    @Operation(summary = "Consultar consumo mensual", description = "Horas incluidas, usadas, restantes y excedentes (RF-10)")
    public MemberConsumptionResponse consumption(
            @PathVariable Long id,
            @Parameter(description = "Mes en formato yyyy-MM; por defecto el mes actual")
            @RequestParam(required = false) String mes
    ) {
        return memberService.getMonthlyConsumption(id, parseMonth(mes));
    }

    private YearMonth parseMonth(String mes) {
        if (mes == null || mes.isBlank()) {
            return null;
        }
        try {
            return YearMonth.parse(mes.trim());
        } catch (DateTimeParseException exception) {
            throw new BadRequestException("El parametro mes debe tener el formato yyyy-MM");
        }
    }
}
