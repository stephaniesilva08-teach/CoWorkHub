package com.coworkhub.config.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * Responde 401 con el mismo cuerpo de error uniforme de la API.
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException
    ) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(errorBody(
                "Se requiere un token JWT valido",
                "NO_AUTORIZADO"
        ));
    }

    private String errorBody(String message, String code) {
        return "{\"error\":\"" + message + "\",\"codigo\":\"" + code + "\",\"timestamp\":\"" + Instant.now() + "\"}";
    }
}
