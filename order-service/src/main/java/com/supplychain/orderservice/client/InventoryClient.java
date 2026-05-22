package com.supplychain.orderservice.client;

import com.supplychain.orderservice.dto.InventoryResponse;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.HashMap;
import java.util.Map;

/**
 * Client component for communicating with the Inventory Service.
 * Uses RestTemplate with Resilience4j circuit breaker protection.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class InventoryClient {

    private final RestTemplate restTemplate;

    @Value("${inventory.service.url:http://inventory-service:8082}")
    private String inventoryServiceUrl;

    /**
     * Checks if the requested quantity is available in inventory for a given product.
     *
     * @param productId the product identifier
     * @param quantity  the required quantity
     * @return true if sufficient stock is available, false otherwise or on failure
     */
    @CircuitBreaker(name = "inventoryService", fallbackMethod = "checkInventoryFallback")
    public boolean checkInventory(String productId, Integer quantity) {
        log.info("Checking inventory for productId={}, quantity={}", productId, quantity);

        String url = UriComponentsBuilder
                .fromHttpUrl(inventoryServiceUrl)
                .pathSegment("api", "v1", "inventory", productId)
                .toUriString();

        try {
            ResponseEntity<InventoryResponse> response = restTemplate.getForEntity(url, InventoryResponse.class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                InventoryResponse inventory = response.getBody();
                boolean available = inventory.getAvailableStock() != null
                        && inventory.getAvailableStock() >= quantity;
                log.info("Inventory check for productId={}: availableStock={}, required={}, available={}",
                        productId, inventory.getAvailableStock(), quantity, available);
                return available;
            }

            log.warn("Inventory check returned non-2xx status for productId={}: {}", productId, response.getStatusCode());
            return false;
        } catch (Exception ex) {
            log.error("Error checking inventory for productId={}: {}", productId, ex.getMessage());
            throw ex;
        }
    }

    /**
     * Reserves the requested quantity of a product in inventory.
     *
     * @param productId the product identifier
     * @param quantity  the quantity to reserve
     * @return true if reservation was successful, false otherwise or on failure
     */
    @CircuitBreaker(name = "inventoryService", fallbackMethod = "reserveInventoryFallback")
    public boolean reserveInventory(String productId, Integer quantity) {
        log.info("Reserving inventory for productId={}, quantity={}", productId, quantity);

        String url = UriComponentsBuilder
                .fromHttpUrl(inventoryServiceUrl)
                .pathSegment("api", "v1", "inventory", productId, "reserve")
                .toUriString();

        try {
            Map<String, Integer> requestBody = new HashMap<>();
            requestBody.put("quantity", quantity);

            ResponseEntity<Void> response = restTemplate.exchange(
                    url,
                    org.springframework.http.HttpMethod.PUT,
                    new org.springframework.http.HttpEntity<>(requestBody),
                    Void.class
            );

            boolean success = response.getStatusCode().is2xxSuccessful();
            log.info("Inventory reservation for productId={}, quantity={}: success={}",
                    productId, quantity, success);
            return success;
        } catch (Exception ex) {
            log.error("Error reserving inventory for productId={}: {}", productId, ex.getMessage());
            throw ex;
        }
    }

    /**
     * Fallback method for checkInventory when circuit breaker is open or call fails.
     *
     * @param productId the product identifier
     * @param quantity  the required quantity
     * @param ex        the exception that triggered the fallback
     * @return false indicating inventory cannot be confirmed
     */
    public boolean checkInventoryFallback(String productId, Integer quantity, Throwable ex) {
        log.warn("Circuit breaker triggered for checkInventory - productId={}, quantity={}, reason={}",
                productId, quantity, ex.getMessage());
        return false;
    }

    /**
     * Fallback method for reserveInventory when circuit breaker is open or call fails.
     *
     * @param productId the product identifier
     * @param quantity  the quantity to reserve
     * @param ex        the exception that triggered the fallback
     * @return false indicating reservation could not be completed
     */
    public boolean reserveInventoryFallback(String productId, Integer quantity, Throwable ex) {
        log.warn("Circuit breaker triggered for reserveInventory - productId={}, quantity={}, reason={}",
                productId, quantity, ex.getMessage());
        return false;
    }
}
