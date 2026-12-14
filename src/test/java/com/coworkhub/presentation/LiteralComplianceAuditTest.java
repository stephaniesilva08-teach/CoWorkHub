package com.coworkhub.presentation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.support.AcceptanceTestSupport;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDateTime;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

/**
 * Comprobaciones literales del enunciado que no cubren los escenarios principales:
 * RN-11 no declara unico el nombre de la sede, RN-12 y los DELETE, y la precedencia
 * entre 403 por propiedad y 404 por recurso inexistente.
 */
@Transactional
class LiteralComplianceAuditTest extends AcceptanceTestSupport {

    @Test
    @DisplayName("RN-11: el nombre de la sede no es unico; crear y actualizar con nombres repetidos funciona")
    void locationNamesAreNotGloballyUnique() throws Exception {
        String first = locationJson("Sede Repetida", "Bogota", "Calle 1");
        String second = locationJson("Sede Repetida", "Medellin", "Calle 2");

        long firstId = createAndGetId("/api/sedes", first);
        long secondId = createAndGetId("/api/sedes", second);
        assertThat(firstId).isNotEqualTo(secondId);

        mockMvc.perform(put("/api/sedes/{id}", secondId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(locationJson("Sede Repetida", "Cali", "Calle 3")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Sede Repetida"))
                .andExpect(jsonPath("$.city").value("Cali"));
    }

    @Test
    @DisplayName("Valores que el enunciado permite: tarifa 0, plan sin reservas y usuario/contrasena cortos")
    void specPermittedEdgeValuesAreAccepted() throws Exception {
        String planBody = """
                {"name":"Plan Sin Reservas","includedHoursPerMonth":0,"overageDiscount":0,"maxActiveBookings":0}
                """;
        long planId = createAndGetId("/api/planes", planBody);

        String roomBody = """
                {"name":"Sala Gratis","type":"DESK","capacity":1,"hourlyRate":0,"active":true,"locationId":%d}
                """.formatted(location.getId());
        createAndGetId("/api/salas", roomBody);

        String memberBody = """
                {"documentNumber":"9000","fullName":"Usuario Corto","email":"corto@test.com",
                 "membershipPlanId":%d,"username":"x","password":"y"}
                """.formatted(planId);
        long memberId = createAndGetId("/api/miembros", memberBody);

        mockMvc.perform(get("/api/miembros/{id}", memberId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("x"));
    }

    @Test
    @DisplayName("DELETE: responde 200 sin cuerpo y el miembro sin reservas elimina tambien su cuenta")
    void deletingMemberWithoutBookingsRemovesItsAccount() throws Exception {
        Long accountId = userAccountRepository.findByUsername("carlos").orElseThrow().getId();

        mockMvc.perform(delete("/api/miembros/{id}", carlos.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        userAccountRepository.flush();
        assertThat(memberRepository.findById(carlos.getId())).isEmpty();
        assertThat(userAccountRepository.findById(accountId)).isEmpty();
    }

    @Test
    @DisplayName("DELETE: una sala sin reservas se elimina con 200 sin cuerpo y conserva el equipamiento")
    void deletingRoomWithoutBookingsKeepsEquipment() throws Exception {
        Equipment projector = equipmentRepository.findAll().getFirst();

        mockMvc.perform(delete("/api/salas/{id}", roomA.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(content().string(""));

        roomRepository.flush();
        assertThat(roomRepository.findById(roomA.getId())).isEmpty();
        assertThat(equipmentRepository.findById(projector.getId())).isPresent();
    }

    @Test
    @DisplayName("RN-13: un MEMBER no puede operar sobre miembros, reservas ni consumo de otro")
    void memberCannotOperateOnAnotherMembersData() throws Exception {
        mockMvc.perform(get("/api/miembros/{id}", carlos.getId())
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));

        mockMvc.perform(get("/api/miembros/{id}/consumo", carlos.getId())
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));

        mockMvc.perform(get("/api/reservas")
                        .param("miembroId", carlos.getId().toString())
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));

        String body = bookingJson(roomB.getId(), carlos.getId(), tomorrowAt(10), tomorrowAt(11));
        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));

        long carlosBookingId = createAndGetId("/api/reservas", body, adminToken);

        mockMvc.perform(get("/api/reservas/{id}", carlosBookingId)
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/reservas/{id}/servicios", carlosBookingId)
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"serviceId":%d,"quantity":1}
                                """.formatted(catering.getId())))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/reservas/{id}/servicios/{servicioId}", carlosBookingId, catering.getId())
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/reservas/{id}/cancelar", carlosBookingId)
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("404: un recurso inexistente devuelve 404 y no 403, tambien para un MEMBER")
    void nonexistentResourcesReturnNotFoundForMember() throws Exception {
        mockMvc.perform(get("/api/miembros/{id}", 999_999L)
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"));

        mockMvc.perform(get("/api/miembros/{id}/consumo", 999_999L)
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"));

        mockMvc.perform(get("/api/reservas/{id}", 999_999L)
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"));

        mockMvc.perform(post("/api/reservas/{id}/cancelar", 999_999L)
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/reservas/{id}/servicios", 999_999L)
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"serviceId":%d,"quantity":1}
                                """.formatted(catering.getId())))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/reservas/{id}/servicios/{servicioId}", 999_999L, catering.getId())
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("RN-11: los duplicados declarados devuelven 409, salvo el nombre de sede")
    void duplicateRulesReturnConflictExceptLocationName() throws Exception {
        assertConflict(post("/api/equipamientos"), adminToken, """
                {"name":"Proyector"}
                """);
        assertConflict(post("/api/servicios-adicionales"), adminToken, """
                {"name":"Catering","unitPrice":10}
                """);
        assertConflict(post("/api/planes"), adminToken, """
                {"name":"Plan Test","includedHoursPerMonth":1,"overageDiscount":0,"maxActiveBookings":1}
                """);
        assertConflict(post("/api/salas"), adminToken, """
                {"name":"Sala A","type":"MEETING_ROOM","capacity":2,"hourlyRate":10,
                 "active":true,"locationId":%d}
                """.formatted(location.getId()));
        assertConflict(post("/api/miembros"), adminToken, """
                {"documentNumber":"1001","fullName":"Otra Ana","email":"otra@test.com",
                 "membershipPlanId":%d,"username":"otra","password":"clave"}
                """.formatted(plan.getId()));
        assertConflict(post("/api/miembros"), adminToken, """
                {"documentNumber":"2001","fullName":"Otra Ana","email":"ana@test.com",
                 "membershipPlanId":%d,"username":"otra","password":"clave"}
                """.formatted(plan.getId()));
        assertConflict(post("/api/miembros"), adminToken, """
                {"documentNumber":"2002","fullName":"Otra Ana","email":"otra2@test.com",
                 "membershipPlanId":%d,"username":"ana","password":"clave"}
                """.formatted(plan.getId()));

        String anotherLocation = locationJson("Otra Sede", "Cali", "Calle 9");
        long anotherLocationId = createAndGetId("/api/sedes", anotherLocation);
        createAndGetId("/api/salas", """
                {"name":"Sala A","type":"DESK","capacity":2,"hourlyRate":10,
                 "active":true,"locationId":%d}
                """.formatted(anotherLocationId));
    }

    @Test
    @DisplayName("RN-12: no se elimina nada en uso y DELETE de un recurso inexistente devuelve 404")
    void deleteRulesAreEnforced() throws Exception {
        mockMvc.perform(delete("/api/sedes/{id}", location.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-12"));

        mockMvc.perform(delete("/api/planes/{id}", plan.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-12"));

        Equipment projector = equipmentRepository.findAll().getFirst();
        mockMvc.perform(delete("/api/equipamientos/{id}", projector.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-12"));

        Booking booking = saveBooking(
                roomA, ana, tomorrowAt(10), tomorrowAt(11), BookingStatus.CONFIRMED
        );
        bookingServiceAddService(booking, catering);

        mockMvc.perform(delete("/api/servicios-adicionales/{id}", catering.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-12"));

        mockMvc.perform(delete("/api/salas/{id}", roomA.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-12"));

        mockMvc.perform(delete("/api/miembros/{id}", ana.getId())
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-12"));

        mockMvc.perform(delete("/api/sedes/{id}", 999_999L)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo").value("RECURSO_NO_ENCONTRADO"));
    }

    @Test
    @DisplayName("Formato de error uniforme en 400, 401, 403, 404 y 409")
    void errorBodiesHaveTheSameShape() throws Exception {
        assertErrorShape(mockMvc.perform(get("/api/sedes"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString());

        assertErrorShape(mockMvc.perform(get("/api/sedes/{id}", 999_999L)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andReturn().getResponse().getContentAsString());

        assertErrorShape(mockMvc.perform(post("/api/sedes")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(locationJson("Sin Permiso", "Cali", "Calle 1")))
                .andExpect(status().isForbidden())
                .andReturn().getResponse().getContentAsString());

        assertErrorShape(mockMvc.perform(post("/api/sedes")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"city":"Cali","address":"Calle 1","openingTime":"08:00:00","closingTime":"18:00:00"}
                                """))
                .andExpect(status().isBadRequest())
                .andReturn().getResponse().getContentAsString());

        assertErrorShape(mockMvc.perform(post("/api/equipamientos")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Proyector"}
                                """))
                .andExpect(status().isConflict())
                .andReturn().getResponse().getContentAsString());
    }

    @Test
    @DisplayName("Content-Type no soportado devuelve 400 uniforme, no 500")
    void unsupportedMediaTypeReturnsUniformBadRequest() throws Exception {
        String body = mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("admin"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("SOLICITUD_INVALIDA"))
                .andReturn().getResponse().getContentAsString();

        assertErrorShape(body);
    }

    private void assertErrorShape(String body) {
        assertThat(JsonPath.<Object>read(body, "$.error")).isNotNull();
        assertThat(JsonPath.<Object>read(body, "$.codigo")).isNotNull();
        assertThat(JsonPath.<Object>read(body, "$.timestamp")).isNotNull();
    }

    private void assertConflict(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder builder,
                                String token, String body) throws Exception {
        mockMvc.perform(builder.header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("RN-11"));
    }

    private long createAndGetId(String path, String body) throws Exception {
        return createAndGetId(path, body, adminToken);
    }

    private long createAndGetId(String path, String body, String token) throws Exception {
        String response = mockMvc.perform(post(path)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private void bookingServiceAddService(Booking booking, com.coworkhub.persistence.entity.AdditionalService service) {
        booking.addItem(new com.coworkhub.persistence.entity.BookingItem(
                service, 1, service.getUnitPrice()
        ));
        booking.setServicesCost(service.getUnitPrice());
        booking.setTotalCost(booking.getRoomCost().add(service.getUnitPrice()));
        bookingRepository.saveAndFlush(booking);
    }

    private String locationJson(String name, String city, String address) {
        return """
                {"name":"%s","city":"%s","address":"%s","openingTime":"08:00:00","closingTime":"20:00:00"}
                """.formatted(name, city, address);
    }

    private String bookingJson(Long roomId, Long memberId, LocalDateTime start, LocalDateTime end) {
        return """
                {"roomId":%d,"memberId":%d,"startTime":"%s","endTime":"%s","attendees":2}
                """.formatted(roomId, memberId, start, end);
    }

    private LocalDateTime tomorrowAt(int hour) {
        return tomorrow().atTime(hour, 0);
    }
}
