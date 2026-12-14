package com.coworkhub.presentation;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.support.AcceptanceTestSupport;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;

/**
 * Pruebas de seguridad: token ausente, alterado o vencido, permisos por rol,
 * propiedad del recurso y endpoints publicos.
 */
@Transactional
class SecurityAuditTest extends AcceptanceTestSupport {

    @Value("${coworkhub.jwt.secret}")
    private String jwtSecret;

    @Test
    @DisplayName("Sin token: 401 con el cuerpo de error uniforme")
    void protectedEndpointWithoutTokenReturnsUniformUnauthorized() throws Exception {
        mockMvc.perform(get("/api/sedes"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTORIZADO"))
                .andExpect(jsonPath("$.error").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    @DisplayName("Token vencido: 401 con el cuerpo de error uniforme")
    void expiredTokenReturnsUniformUnauthorized() throws Exception {
        Instant now = Instant.now();
        String expired = Jwts.builder()
                .subject("ana")
                .claim("role", "MEMBER")
                .claim("miembroId", ana.getId())
                .issuedAt(Date.from(now.minus(2, ChronoUnit.HOURS)))
                .expiration(Date.from(now.minus(1, ChronoUnit.HOURS)))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();

        mockMvc.perform(get("/api/reservas")
                        .header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("NO_AUTORIZADO"))
                .andExpect(jsonPath("$.error").isNotEmpty())
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    @DisplayName("Solo ADMIN escribe catalogos: MEMBER y RECEPTIONIST reciben 403")
    void onlyAdminCanWriteCatalogs() throws Exception {
        String body = """
                {"name":"Sede Prohibida","city":"Cali","address":"Calle 1",
                 "openingTime":"08:00:00","closingTime":"18:00:00"}
                """;

        mockMvc.perform(post("/api/sedes")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));

        mockMvc.perform(post("/api/sedes")
                        .header("Authorization", "Bearer " + receptionToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
    }

    @Test
    @DisplayName("MEMBER no puede confirmar ni completar reservas")
    void memberCannotConfirmOrCompleteBookings() throws Exception {
        Booking booking = saveBooking(
                roomA, ana, tomorrow().atTime(10, 0), tomorrow().atTime(11, 0), BookingStatus.PENDING
        );

        mockMvc.perform(post("/api/reservas/{id}/confirmar", booking.getId())
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));

        mockMvc.perform(post("/api/reservas/{id}/completar", booking.getId())
                        .header("Authorization", "Bearer " + anaToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
    }

    @Test
    @DisplayName("MEMBER no puede reservar a nombre de otro miembro")
    void memberCannotCreateBookingForAnotherMember() throws Exception {
        String body = """
                {"roomId":%d,"memberId":%d,"startTime":"%sT10:00:00",
                 "endTime":"%sT11:00:00","attendees":2,"services":[]}
                """.formatted(roomA.getId(), carlos.getId(), tomorrow(), tomorrow());

        mockMvc.perform(post("/api/reservas")
                        .header("Authorization", "Bearer " + anaToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
    }

    @Test
    @DisplayName("Los endpoints publicos no requieren token")
    void publicEndpointsAreAccessibleWithoutToken() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").isNotEmpty());
    }
}
