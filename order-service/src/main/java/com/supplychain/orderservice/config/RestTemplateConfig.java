package com.supplychain.orderservice.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * Configuration for the RestTemplate used to call external services.
 */
@Configuration
public class RestTemplateConfig {

    @Value("${inventory.service.url:http://inventory-service:8082}")
    private String inventoryServiceUrl;

    /**
     * Creates a RestTemplate with configured connection and read timeouts.
     * Connect timeout: 5 seconds
     * Read timeout: 10 seconds
     *
     * @return configured RestTemplate instance
     */
    @Bean
    public RestTemplate restTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(10000);
        return new RestTemplate(factory);
    }
}
