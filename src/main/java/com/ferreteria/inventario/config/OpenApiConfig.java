package com.ferreteria.inventario.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Información que muestra Swagger UI en /swagger-ui.html.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI inventarioOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Ferretería - API de Inventario")
                .description("Gestión de categorías, proveedores, productos, movimientos de inventario y reportes")
                .version("v1"));
    }
}
