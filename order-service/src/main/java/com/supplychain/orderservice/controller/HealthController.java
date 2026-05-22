package com.supplychain.orderservice.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Simple health check controller for liveness probes and basic status verification.
 * For detailed health metrics, use the Spring Actuator endpoint at /actuator/health.
 */
@RestController
@RequestMapping("/health")
@Tag(name = "Health", description = "Service health check endpoints")
public class HealthController {

    /**
     * Returns a simple UP status for liveness checks.
     *
     * @return JSON with status, service name, and current timestamp
     */
    @GetMapping
    @Operation(
            summary = "Health check",
            description = "Returns the current health status of the Order Service. " +
                    "For detailed health information including circuit breaker states, " +
                    "use /actuator/health."
    )
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("status", "UP");
        response.put("service", "order-service");
        response.put("timestamp", LocalDateTime.now().toString());
        return ResponseEntity.ok(response);
    }
}
