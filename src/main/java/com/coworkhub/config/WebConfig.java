package com.coworkhub.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Sirve la SPA como pagina de bienvenida en la raiz del contexto.
 * Spring Boot 4 ya no registra automaticamente index.html al usar un manejador
 * global de excepciones, por lo que se declara explicitamente.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        registry.addViewController("/").setViewName("forward:/index.html");
    }
}
