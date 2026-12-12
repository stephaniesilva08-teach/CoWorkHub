package com.coworkhub.presentation.docs;

import com.coworkhub.business.dto.ErrorResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Respuestas de error comunes documentadas en Swagger con el cuerpo unico de la API.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@ApiResponses({
        @ApiResponse(responseCode = "400", description = "Datos faltantes o con formato invalido",
                content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(name = "validacion",
                                value = "{\"error\":\"name: El nombre de la sede es obligatorio\",\"codigo\":\"VALIDACION\",\"timestamp\":\"2030-06-03T13:00:00Z\"}"))),
        @ApiResponse(responseCode = "401", description = "Sin token, token alterado o vencido",
                content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(name = "noAutorizado",
                                value = "{\"error\":\"Se requiere un token JWT valido\",\"codigo\":\"NO_AUTORIZADO\",\"timestamp\":\"2030-06-03T13:00:00Z\"}"))),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso o no es dueno del recurso",
                content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(name = "accesoDenegado",
                                value = "{\"error\":\"El usuario no tiene permiso para realizar esta operacion\",\"codigo\":\"ACCESO_DENEGADO\",\"timestamp\":\"2030-06-03T13:00:00Z\"}"))),
        @ApiResponse(responseCode = "404", description = "El recurso no existe",
                content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(name = "noEncontrado",
                                value = "{\"error\":\"Sala no encontrada con id: 99\",\"codigo\":\"RECURSO_NO_ENCONTRADO\",\"timestamp\":\"2030-06-03T13:00:00Z\"}"))),
        @ApiResponse(responseCode = "409", description = "Se viola una regla de negocio o hay un duplicado",
                content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(name = "reglaDeNegocio",
                                value = "{\"error\":\"La sala ya esta reservada en ese horario\",\"codigo\":\"RN-01\",\"timestamp\":\"2030-06-03T13:00:00Z\"}")))
})
public @interface ApiStandardErrors {
}
