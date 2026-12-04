package com.itau.pix;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Documento OpenAPI em /v3/api-docs (Swagger UI em /swagger-ui.html).
 * Toda rota exige o Bearer, menos as marcadas com {@code @SecurityRequirements} vazio (o login).
 */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI pixOpenApi() {
        return new OpenAPI()
                .info(new Info().title("Cadastro de Chaves PIX").version("v1")
                        .description("Inclusao, alteracao, inativacao e consulta de chaves PIX. "
                                + "Faca POST /api/v1/auth/login e envie o token em Authorization: Bearer <token>."))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
