package com.coworkhub.business.exception;

/**
 * Excepcion cuando se viola una regla de negocio RN-01..RN-12 o existe un duplicado (HTTP 409).
 */
public class BusinessRuleException extends RuntimeException {

    private final String code;

    public BusinessRuleException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
