package com.coworkhub.config.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * Responde 403 con el mismo cuerpo de error uniforme de la API.
 */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write(errorBody(
                "El usuario no tiene permiso para realizar esta operacion",
                "ACCESO_DENEGADO"
        ));
    }

    private String errorBody(String message, String code) {
        return "{\"error\":\"" + message + "\",\"codigo\":\"" + code + "\",\"timestamp\":\"" + Instant.now() + "\"}";
    }
}
