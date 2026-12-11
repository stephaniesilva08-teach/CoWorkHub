package com.coworkhub.config;

import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Configuracion central de beans y validacion de parametros de arranque de CoWorkHub.
 */
@Configuration
public class AppConfig {

    @Value("${coworkhub.jwt.secret}")
    private String jwtSecret;

    @Value("${coworkhub.jwt.expiration-minutes}")
    private long jwtExpirationMinutes;

    @Value("${coworkhub.booking.min-advance-minutes}")
    private long minAdvanceMinutes;

    @Value("${coworkhub.booking.min-duration-minutes}")
    private long minDurationMinutes;

    @Value("${coworkhub.booking.max-duration-minutes}")
    private long maxDurationMinutes;

    @Value("${coworkhub.booking.slot-step-minutes}")
    private long slotStepMinutes;

    @PostConstruct
    public void validateConfiguration() {
        if (jwtSecret == null || jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("La clave JWT debe tener al menos 32 bytes (256 bits)");
        }
        if (jwtExpirationMinutes <= 0) {
            throw new IllegalStateException("La expiracion del JWT debe ser positiva");
        }
        if (minAdvanceMinutes < 0 || minDurationMinutes <= 0 || maxDurationMinutes < minDurationMinutes || slotStepMinutes <= 0) {
            throw new IllegalStateException("Las reglas temporales de reserva en configuracion son invalidas");
        }
    }

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
