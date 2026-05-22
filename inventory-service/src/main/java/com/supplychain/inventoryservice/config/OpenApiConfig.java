package com.supplychain.inventoryservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI inventoryServiceOpenAPI() {
        return new OpenAPI()
                .components(new Components())
                .info(new Info()
                        .title("Inventory Service API")
                        .description(
                                "REST API for managing product inventory in the Supply Chain Order Processing System. "
                                + "Provides endpoints to query inventory levels, reserve stock for orders, "
                                + "and release stock when orders are cancelled.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Supply Chain Engineering Team")
                                .email("supplychain-eng@walmart.com")
                                .url("https://supplychain.walmart.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8082")
                                .description("Local Development Server"),
                        new Server()
                                .url("http://inventory-service:8082")
                                .description("Docker Compose Internal Network")));
    }
}
