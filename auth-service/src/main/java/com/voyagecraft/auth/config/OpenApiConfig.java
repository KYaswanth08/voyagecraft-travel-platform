package com.voyagecraft.auth.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/** Swagger UI at http://localhost:8085/swagger-ui.html: log in here to get the JWT for the other services. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI authServiceOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("VoyageCraft Auth Service - JWT")
                        .version("1.0.0")
                        .description("""
                                Register or log in to get a **JWT**. Demo accounts: `admin / admin123` (ADMIN), \
                                `traveler / traveler123` (TRAVELER).

                                Copy `token` from the login response and paste it into **Authorize** on \
                                http://localhost:8081/swagger-ui.html to run the package CRUD operations."""))
                .servers(List.of(
                        new Server().url("http://localhost:8080").description("API Gateway"),
                        new Server().url("http://localhost:8085").description("Auth Service directly")));
    }
}
