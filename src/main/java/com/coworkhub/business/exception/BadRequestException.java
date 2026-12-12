package com.coworkhub.business.exception;

/**
 * Excepcion para solicitudes con datos invalidos detectados en logica de negocio (HTTP 400).
 */
public class BadRequestException extends RuntimeException {

    private final String code;

    public BadRequestException(String message) {
        this("SOLICITUD_INVALIDA", message);
    }

    public BadRequestException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
