package com.demka.demkaserver.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI-схема и кнопка Authorize в Swagger UI.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI springBootChatOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("SpringBootChat API")
                        .version("2.0.0")
                        .description("Long polling чат: комнаты, сообщения и обновления в реальном времени."))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("API key")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
