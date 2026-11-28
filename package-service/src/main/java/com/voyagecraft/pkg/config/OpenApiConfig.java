package com.voyagecraft.pkg.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Swagger UI at http://localhost:8081/swagger-ui.html. Requests are sent through the API Gateway (8080), so the
 * JWT from "Authorize" is checked there and the gateway passes the user's role on to this service.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI packageServiceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("VoyageCraft Package Service - CRUD")
                        .version("1.0.0")
                        .description("""
                                CRUD on travel packages, sent through the **API Gateway** with a **JWT**.

                                1. Get a token: open http://localhost:8085/swagger-ui.html, run **POST /auth/login** with \
                                `{"username":"admin","password":"admin123"}` and copy `token`.
                                2. Click **Authorize** here and paste the token.
                                3. Try **POST** (create), **GET** (read), **PUT** (update), **DELETE** (remove).

                                Reading is public; create, update and delete need an ADMIN token (401 without a token, \
                                403 with a traveler token)."""))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("API Gateway (JWT checked)"),
                        new Server().url("http://localhost:8081").description("Package Service directly (no JWT check)")))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
