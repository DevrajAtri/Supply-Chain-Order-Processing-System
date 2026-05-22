package com.supplychain.notificationservice.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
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
    public OpenAPI notificationServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Notification Service API")
                        .description("REST API for the Notification Service in the Supply Chain Order Processing System. " +
                                "This service listens for order events via RabbitMQ and stores notifications " +
                                "that can be queried per customer.")
                        .version("v1.0.0")
                        .contact(new Contact()
                                .name("Supply Chain Team")
                                .email("supplychain@walmart.com")
                                .url("https://github.com/walmart/supply-chain-system"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                .externalDocs(new ExternalDocumentation()
                        .description("Supply Chain System Wiki")
                        .url("https://wiki.walmart.com/supply-chain-system"))
                .servers(List.of(
                        new Server().url("http://localhost:8083").description("Local Development Server"),
                        new Server().url("http://notification-service:8083").description("Docker Internal Server")
                ));
    }
}
