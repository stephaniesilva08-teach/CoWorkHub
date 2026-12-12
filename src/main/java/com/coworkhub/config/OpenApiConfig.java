package com.coworkhub.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Metadatos de OpenAPI, esquema Bearer y agrupacion de endpoints en Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    private static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI coworkHubOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("CoWorkHub API")
                        .version("1.0.0")
                        .description("""
                                API REST para la gestion de una red de coworking: sedes, salas, equipamiento,
                                planes de membresia, miembros, disponibilidad y reservas.

                                Autenticacion: obtenga el JWT con POST /auth/login y use el boton Authorize
                                con el esquema bearerAuth. Los tokens vencen a los 60 minutos.
                                """)
                        .contact(new Contact().name("CoWorkHub").email("soporte@coworkhub.com")))
                .addServersItem(new Server().url("http://localhost:8080").description("Servidor local"))
                .components(new Components().addSecuritySchemes(BEARER_SCHEME,
                        new SecurityScheme()
                                .name(BEARER_SCHEME)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Pegue unicamente el token devuelto por /auth/login")));
    }

    @Bean
    public GroupedOpenApi authGroup() {
        return GroupedOpenApi.builder()
                .group("01-autenticacion")
                .displayName("01 - Autenticacion y plataforma")
                .pathsToMatch("/auth/**")
                .build();
    }

    @Bean
    public GroupedOpenApi catalogGroup() {
        return GroupedOpenApi.builder()
                .group("02-catalogos")
                .displayName("02 - Catalogos")
                .pathsToMatch("/api/sedes/**", "/api/salas/**", "/api/equipamientos/**",
                        "/api/servicios-adicionales/**", "/api/planes/**")
                .build();
    }

    @Bean
    public GroupedOpenApi memberGroup() {
        return GroupedOpenApi.builder()
                .group("03-miembros")
                .displayName("03 - Miembros y consumo")
                .pathsToMatch("/api/miembros/**")
                .build();
    }

    @Bean
    public GroupedOpenApi availabilityGroup() {
        return GroupedOpenApi.builder()
                .group("04-disponibilidad")
                .displayName("04 - Disponibilidad")
                .pathsToMatch("/api/disponibilidad/**")
                .build();
    }

    @Bean
    public GroupedOpenApi bookingGroup() {
        return GroupedOpenApi.builder()
                .group("05-reservas")
                .displayName("05 - Reservas")
                .pathsToMatch("/api/reservas/**")
                .build();
    }
}
