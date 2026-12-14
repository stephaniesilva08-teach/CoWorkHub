package com.coworkhub.presentation.docs;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Respuesta exitosa 200 documentada en Swagger con el esquema del tipo de retorno.
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@ApiResponse(responseCode = "200", description = "Operacion exitosa", useReturnTypeSchema = true)
public @interface ApiOkResponse {
}
