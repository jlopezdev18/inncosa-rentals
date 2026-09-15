package com.inncosa.rentals.shared.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI inncosaRentalsOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Inncosa Rentas API")
                        .version("v1")
                        .description("API para controlar rentas de maquinas y equipos de Ferreteria Inncosa."));
    }
}
