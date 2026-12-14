package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.BookingCreateRequest;
import com.coworkhub.business.dto.BookingResponse;
import com.coworkhub.business.dto.BookingServiceItemRequest;
import com.coworkhub.business.service.BookingService;
import com.coworkhub.business.service.impl.AuthorizationServiceImpl;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.presentation.docs.ApiCreatedResponse;
import com.coworkhub.presentation.docs.ApiOkResponse;
import com.coworkhub.presentation.docs.ApiStandardErrors;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservas")
@Tag(name = "Reservas", description = "Creacion, consulta, servicios, confirmacion, cancelacion y cierre (RF-04 a RF-09)")
@SecurityRequirement(name = "bearerAuth")
@ApiStandardErrors
public class BookingController {

    private final BookingService bookingService;
    private final AuthorizationServiceImpl authorizationService;

    public BookingController(BookingService bookingService, AuthorizationServiceImpl authorizationService) {
        this.bookingService = bookingService;
        this.authorizationService = authorizationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @ApiCreatedResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or @authorizationService.canCreateForMember(authentication, #request.memberId())")
    @Operation(summary = "Crear reserva", description = "ADMIN/RECEPTIONIST reservan para cualquier miembro; MEMBER solo a su nombre. "
            + "Devuelve el costo calculado con las reglas RN-01 a RN-07")
    public BookingResponse create(@Valid @RequestBody BookingCreateRequest request, Authentication authentication) {
        Long memberId = authorizationService.resolveMemberIdForCreation(authentication, request.memberId());
        BookingCreateRequest effectiveRequest = new BookingCreateRequest(
                request.roomId(),
                memberId,
                request.startTime(),
                request.endTime(),
                request.attendees(),
                request.services()
        );
        return bookingService.create(effectiveRequest);
    }

    @GetMapping("/{id}")
    @ApiOkResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or @authorizationService.isOwnBooking(authentication, #id)")
    @Operation(summary = "Consultar una reserva", description = "Un MEMBER solo puede ver sus propias reservas")
    public BookingResponse findById(@PathVariable Long id) {
        return bookingService.findById(id);
    }

    @GetMapping
    @ApiOkResponse
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Listar reservas", description = "Filtre por miembroId, salaId+fecha o estado. "
            + "Un MEMBER siempre queda restringido a su propio miembroId")
    public List<BookingResponse> findFiltered(
            @Parameter(description = "Id del miembro") @RequestParam(required = false) Long miembroId,
            @Parameter(description = "Id de la sala") @RequestParam(required = false) Long salaId,
            @Parameter(description = "Fecha ISO yyyy-MM-dd de inicio de la reserva")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @Parameter(description = "PENDING, CONFIRMED, COMPLETED o CANCELLED")
            @RequestParam(required = false) BookingStatus estado,
            Authentication authentication
    ) {
        Long effectiveMemberId = authorizationService.effectiveMemberFilter(authentication, miembroId);
        return bookingService.findFiltered(effectiveMemberId, salaId, fecha, estado);
    }

    @PostMapping("/{id}/servicios")
    @ApiOkResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or @authorizationService.isOwnBooking(authentication, #id)")
    @Operation(summary = "Agregar servicio a una reserva", description = "Solo si la reserva esta PENDING (RN-10) y recalcula costos (RF-06)")
    public BookingResponse addService(
            @PathVariable Long id,
            @Valid @RequestBody BookingServiceItemRequest request
    ) {
        return bookingService.addService(id, request);
    }

    @DeleteMapping("/{id}/servicios/{servicioId}")
    @ApiOkResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or @authorizationService.isOwnBooking(authentication, #id)")
    @Operation(summary = "Quitar servicio de una reserva", description = "Solo si la reserva esta PENDING (RN-10) y recalcula costos (RF-06)")
    public void removeService(@PathVariable Long id, @PathVariable Long servicioId) {
        bookingService.removeService(id, servicioId);
    }

    @PostMapping("/{id}/confirmar")
    @ApiOkResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Confirmar reserva", description = "Transicion PENDING -> CONFIRMED (RN-09)")
    public BookingResponse confirm(@PathVariable Long id) {
        return bookingService.confirm(id);
    }

    @PostMapping("/{id}/cancelar")
    @ApiOkResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST') or @authorizationService.isOwnBooking(authentication, #id)")
    @Operation(summary = "Cancelar reserva", description = "Aplica RN-08 y devuelve el cancellationFee")
    public BookingResponse cancel(@PathVariable Long id) {
        return bookingService.cancel(id);
    }

    @PostMapping("/{id}/completar")
    @ApiOkResponse
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Operation(summary = "Completar reserva", description = "Transicion CONFIRMED -> COMPLETED (RN-09)")
    public BookingResponse complete(@PathVariable Long id) {
        return bookingService.complete(id);
    }
}
