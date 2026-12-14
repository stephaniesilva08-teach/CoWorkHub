package com.coworkhub.presentation.docs;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Respuesta exitosa 201 documentada en Swagger con el esquema del tipo de retorno.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@ApiResponse(responseCode = "201", description = "Recurso creado", useReturnTypeSchema = true)
public @interface ApiCreatedResponse {
}
