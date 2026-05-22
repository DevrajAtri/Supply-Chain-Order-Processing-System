package com.supplychain.orderservice.config;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Resilience4j configuration providing a programmatic CircuitBreakerRegistry
 * with a custom configuration for the inventory service.
 * Note: The application.yml also configures the circuit breaker; this bean
 * acts as an additional registry for programmatic access and overrides if needed.
 */
@Configuration
public class ResilienceConfig {

    /**
     * Creates a CircuitBreakerRegistry with a custom configuration for the inventoryService.
     * These settings mirror the application.yml configuration and can be used
     * for programmatic circuit breaker access.
     *
     * @return a configured CircuitBreakerRegistry
     */
    @Bean
    public CircuitBreakerRegistry circuitBreakerRegistry() {
        CircuitBreakerConfig inventoryServiceConfig = CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(10)
                .minimumNumberOfCalls(5)
                .failureRateThreshold(50.0f)
                .waitDurationInOpenState(Duration.ofSeconds(10))
                .permittedNumberOfCallsInHalfOpenState(3)
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                .recordExceptions(
                        org.springframework.web.client.ResourceAccessException.class,
                        org.springframework.web.client.HttpServerErrorException.class,
                        java.io.IOException.class
                )
                .build();

        CircuitBreakerRegistry registry = CircuitBreakerRegistry.ofDefaults();
        registry.circuitBreaker("inventoryService", inventoryServiceConfig);
        return registry;
    }
}
