package com.example.taskboard.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Metadata around the generated OpenAPI document.
 *
 * <p>Paths and schemas are generated from the controllers and records; only the title,
 * version and description are hand-written, so the document cannot drift from the code.
 * Swagger UI reads this document at {@code /v3/api-docs}.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI taskBoardOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Task Board API")
                .version("0.0.1")
                .description("Task Board REST API: CRUD, Redis cache, Kafka events."));
    }
}
