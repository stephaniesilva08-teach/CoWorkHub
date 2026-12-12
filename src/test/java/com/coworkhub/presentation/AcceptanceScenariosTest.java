package com.coworkhub.presentation;

import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.MemberStatus;
import com.coworkhub.persistence.entity.RoomType;
import com.coworkhub.support.AcceptanceTestSupport;
import com.jayway.jsonpath.JsonPath;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

/**
 * Escenarios de aceptacion 1 a 12 y 14 de la Tabla 16.
 */
@Transactional
class AcceptanceScenariosTest extends AcceptanceTestSupport {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    @Test
    @DisplayName("Escenario 1: reservar una sala libre con 2 servicios devuelve 201 y el costo")
    void scenario01_createBookingWithServices() throws Exception {
        String body = bookingJson(roomA.getId(), tomorrow().atTime(10, 0), tomorrow().atTime(12, 0), 4,
                catering.getId(), recording.getId());

        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.memberId").value(ana.getId()))
                .andExpect(jsonPath("$.roomCost").value(closeTo(200.0, 0.001)))
                .andExpect(jsonPath("$.servicesCost").value(closeTo(55.0, 0.001)))
                .andExpect(jsonPath("$.totalCost").value(closeTo(255.0, 0.001)))
                .andExpect(jsonPath("$.items", hasSize(2)));
    }

    @Test
    @DisplayName("Escenario 2: dos reservas que se cruzan devuelven 409 RN-01")
    void scenario02_overlappingBooking() throws Exception {
        createBooking(roomA, ana, tomorrow().atTime(10, 0), tomorrow().atTime(11, 0), 201);

        String overlap = bookingJson(roomA.getId(), tomorrow().atTime(10, 30), tomorrow().atTime(11, 30), 2);
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overlap))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-01"));
    }

    @Test
    @DisplayName("Escenario 3: una reserva que empieza cuando termina otra devuelve 201")
    void scenario03_adjacentBookingsAreAllowed() throws Exception {
        createBooking(roomA, ana, tomorrow().atTime(9, 0), tomorrow().atTime(10, 0), 201);
        createBooking(roomA, ana, tomorrow().atTime(10, 0), tomorrow().atTime(11, 0), 201);
    }

    @Test
    @DisplayName("Escenario 4: 45 minutos o fuera del horario de la sede devuelven 409")
    void scenario04_durationAndScheduleRules() throws Exception {
        String shortBooking = bookingJson(roomA.getId(), tomorrow().atTime(10, 0), tomorrow().atTime(10, 45), 2);
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(shortBooking))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-02"));

        String outsideSchedule = bookingJson(roomA.getId(), tomorrow().atTime(21, 0), tomorrow().atTime(22, 0), 2);
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(outsideSchedule))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-03"));
    }

    @Test
    @DisplayName("Escenario 5: cancelar con 30 horas de anticipacion no genera cargo")
    void scenario05_cancelWith30HoursHasNoFee() throws Exception {
        Booking booking = saveBooking(
                roomB, ana, LocalDateTime.now().plusHours(30), LocalDateTime.now().plusHours(32), BookingStatus.CONFIRMED
        );

        mockMvc.perform(post("/api/reservas/{id}/cancelar", booking.getId())
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.cancellationFee").value(closeTo(0.0, 0.001)));
    }

    @Test
    @DisplayName("Escenario 6: cancelar con 5 horas de anticipacion cobra el 50% de la sala")
    void scenario06_cancelWith5HoursChargesHalfRoomCost() throws Exception {
        Booking booking = saveBooking(
                roomB, ana, LocalDateTime.now().plusHours(5), LocalDateTime.now().plusHours(7), BookingStatus.CONFIRMED
        );

        mockMvc.perform(post("/api/reservas/{id}/cancelar", booking.getId())
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cancellationFee").value(closeTo(50.0, 0.001)));
    }

    @Test
    @DisplayName("Escenario 7: cancelar con 1 hora de anticipacion devuelve 409 RN-08")
    void scenario07_cancelWith1HourIsRejected() throws Exception {
        Booking booking = saveBooking(
                roomB, ana, LocalDateTime.now().plusHours(1), LocalDateTime.now().plusHours(2), BookingStatus.CONFIRMED
        );

        mockMvc.perform(post("/api/reservas/{id}/cancelar", booking.getId())
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-08"));
    }

    @Test
    @DisplayName("Escenario 8: confirmar una reserva cancelada devuelve 409 RN-09")
    void scenario08_confirmCancelledBookingIsRejected() throws Exception {
        Booking booking = saveBooking(
                roomA, ana, tomorrow().atTime(10, 0), tomorrow().atTime(11, 0), BookingStatus.CANCELLED
        );

        mockMvc.perform(post("/api/reservas/{id}/confirmar", booking.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-09"));
    }

    @Test
    @DisplayName("Escenario 9: un miembro que consulta la reserva de otro recibe 403")
    void scenario09_memberCannotSeeOtherMemberBooking() throws Exception {
        Booking booking = saveBooking(
                roomA, carlos, tomorrow().atTime(10, 0), tomorrow().atTime(11, 0), BookingStatus.CONFIRMED
        );

        mockMvc.perform(get("/api/reservas/{id}", booking.getId())
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
    }

    @Test
    @DisplayName("Escenario 10: endpoint protegido sin token o con token alterado devuelve 401")
    void scenario10_protectedEndpointRequiresValidToken() throws Exception {
        mockMvc.perform(get("/api/sedes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTORIZADO"));

        mockMvc.perform(get("/api/sedes").header("Authorization", "Bearer " + anaToken + "alterado"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTORIZADO"));
    }

    @Test
    @DisplayName("Escenario 11: eliminar una sala con reservas futuras devuelve 409 RN-12")
    void scenario11_deleteRoomWithBookingsIsRejected() throws Exception {
        saveBooking(roomA, ana, tomorrow().atTime(10, 0), tomorrow().atTime(11, 0), BookingStatus.CONFIRMED);

        mockMvc.perform(delete("/api/salas/{id}", roomA.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-12"));
    }

    @Test
    @DisplayName("Escenario 12: crear una sede sin nombre devuelve 400")
    void scenario12_createLocationWithoutNameReturns400() throws Exception {
        String body = """
                {"city":"Cali","address":"Calle 1","openingTime":"08:00:00","closingTime":"18:00:00"}
                """;

        mockMvc.perform(post("/api/sedes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"));
    }

    @Test
    @DisplayName("Escenario 14: listar miembros suspendidos devuelve solo los suspendidos")
    void scenario14_filterSuspendedMembers() throws Exception {
        mockMvc.perform(get("/api/miembros").param("estado", "SUSPENDED")
                        .header("Authorization", "Bearer " + receptionToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].fullName").value("Sofia Vargas"))
                .andExpect(jsonPath("$[0].status").value("SUSPENDED"));
    }

    @Test
    @DisplayName("Login devuelve JWT de 60 minutos y /auth/perfil devuelve rol y miembroId")
    void loginAndProfileWork() throws Exception {
        String loginBody = """
                {"username":"ana","password":"ana123"}
                """;
        String response = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.expiresInSeconds").value(3600))
                .andExpect(jsonPath("$.role").value("MEMBER"))
                .andExpect(jsonPath("$.miembroId").value(ana.getId()))
                .andReturn().getResponse().getContentAsString();

        String token = JsonPath.read(response, "$.token");
        mockMvc.perform(get("/auth/perfil").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("ana"))
                .andExpect(jsonPath("$.role").value("MEMBER"))
                .andExpect(jsonPath("$.miembroId").value(ana.getId()));
    }

    @Test
    @DisplayName("Solo ADMIN modifica catalogos; MEMBER y RECEPTIONIST reciben 403")
    void onlyAdminCanWriteCatalogs() throws Exception {
        String body = """
                {"name":"Sede Nueva","city":"Cali","address":"Calle 1","openingTime":"08:00:00","closingTime":"18:00:00"}
                """;
        mockMvc.perform(post("/api/sedes")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/sedes")
                        .header("Authorization", "Bearer " + receptionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/sedes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Un miembro suspendido no puede reservar (RN-05)")
    void suspendedMemberCannotBook() throws Exception {
        ana.setStatus(MemberStatus.SUSPENDED);
        memberRepository.save(ana);

        String body = bookingJson(roomA.getId(), tomorrow().atTime(10, 0), tomorrow().atTime(11, 0), 2);
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-05"));
    }

    @Test
    @DisplayName("RN-06: no se supera el maximo de reservas activas del plan")
    void maxActiveBookingsIsEnforced() throws Exception {
        plan.setMaxActiveBookings(1);
        membershipPlanRepository.save(plan);
        saveBooking(roomB, ana, tomorrow().atTime(15, 0), tomorrow().atTime(16, 0), BookingStatus.CONFIRMED);

        String body = bookingJson(roomA.getId(), tomorrow().atTime(10, 0), tomorrow().atTime(11, 0), 2);
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-06"));
    }

    @Test
    @DisplayName("RN-04: sala inactiva o aforo excedido devuelve 409")
    void inactiveRoomAndCapacityAreEnforced() throws Exception {
        String inactive = bookingJson(inactiveRoom.getId(), tomorrow().atTime(10, 0), tomorrow().atTime(11, 0), 2);
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(inactive))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-04"));

        String tooMany = bookingJson(roomB.getId(), tomorrow().atTime(10, 0), tomorrow().atTime(11, 0), 9);
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(tooMany))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-04"));
    }

    @Test
    @DisplayName("RN-10: no se cambian servicios de una reserva que no esta PENDING")
    void servicesOnlyChangeWhilePending() throws Exception {
        Booking booking = saveBooking(
                roomA, ana, tomorrow().atTime(10, 0), tomorrow().atTime(11, 0), BookingStatus.CONFIRMED
        );
        String body = """
                {"serviceId":%d,"quantity":1}
                """.formatted(catering.getId());

        mockMvc.perform(post("/api/reservas/{id}/servicios", booking.getId())
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-10"));
    }

    @Test
    @DisplayName("RF-10: el consumo mensual calcula horas incluidas, usadas, restantes y excedentes")
    void monthlyConsumptionIsCalculated() throws Exception {
        LocalDateTime firstDay = LocalDate.now().withDayOfMonth(1).atTime(9, 0);
        LocalDateTime secondDay = LocalDate.now().withDayOfMonth(2).atTime(9, 0);
        saveBooking(roomA, ana, firstDay, firstDay.plusHours(2), BookingStatus.COMPLETED);
        saveBooking(roomB, ana, secondDay, secondDay.plusHours(1), BookingStatus.COMPLETED);

        mockMvc.perform(get("/api/miembros/{id}/consumo", ana.getId())
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.includedHours").value(closeTo(0.0, 0.001)))
                .andExpect(jsonPath("$.usedHours").value(closeTo(3.0, 0.001)))
                .andExpect(jsonPath("$.overageHours").value(closeTo(3.0, 0.001)));
    }

    @Test
    @DisplayName("RF-03: la disponibilidad excluye salas ocupadas y filtra por capacidad")
    void availabilityExcludesOccupiedRooms() throws Exception {
        saveBooking(roomA, ana, tomorrow().atTime(10, 0), tomorrow().atTime(11, 0), BookingStatus.CONFIRMED);

        mockMvc.perform(get("/api/disponibilidad")
                        .param("sedeId", location.getId().toString())
                        .param("fecha", tomorrow().toString())
                        .param("horaInicio", "10:00")
                        .param("horaFin", "11:00")
                        .param("capacidadMinima", "5")
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    private void createBooking(com.coworkhub.persistence.entity.Room room, com.coworkhub.persistence.entity.Member member,
                               LocalDateTime start, LocalDateTime end, int expectedStatus) throws Exception {
        String body = """
                {"roomId":%d,"memberId":%d,"startTime":"%s","endTime":"%s","attendees":2}
                """.formatted(room.getId(), member.getId(), ISO.format(start), ISO.format(end));
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(expectedStatus));
    }

    private String bookingJson(Long roomId, LocalDateTime start, LocalDateTime end, int attendees, Long... serviceIds) {
        StringBuilder services = new StringBuilder("[");
        for (int i = 0; i < serviceIds.length; i++) {
            if (i > 0) {
                services.append(',');
            }
            services.append("{\"serviceId\":").append(serviceIds[i]).append(",\"quantity\":1}");
        }
        services.append(']');
        return """
                {"roomId":%d,"startTime":"%s","endTime":"%s","attendees":%d,"services":%s}
                """.formatted(roomId, ISO.format(start), ISO.format(end), attendees, services);
    }
}
