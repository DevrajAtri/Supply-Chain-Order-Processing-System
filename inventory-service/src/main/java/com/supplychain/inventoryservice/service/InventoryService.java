package com.supplychain.inventoryservice.service;

import com.supplychain.inventoryservice.dto.InventoryResponse;
import com.supplychain.inventoryservice.entity.Inventory;
import com.supplychain.inventoryservice.event.OrderCancelledEvent;
import com.supplychain.inventoryservice.exception.InsufficientStockException;
import com.supplychain.inventoryservice.exception.InventoryNotFoundException;
import com.supplychain.inventoryservice.repository.InventoryRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.EnableRetry;
import org.springframework.retry.annotation.Retryable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
@EnableRetry
public class InventoryService {

    private final InventoryRepository inventoryRepository;

    /**
     * Retrieves the current inventory state for the given productId.
     *
     * @param productId the unique product identifier
     * @return InventoryResponse containing stock levels
     * @throws InventoryNotFoundException if no inventory record exists for the productId
     */
    @Transactional(readOnly = true)
    public InventoryResponse getInventory(String productId) {
        log.debug("Fetching inventory for productId: {}", productId);
        Inventory inventory = inventoryRepository.findById(productId)
                .orElseThrow(() -> new InventoryNotFoundException(productId));
        return InventoryResponse.fromEntity(inventory);
    }

    /**
     * Reserves the requested quantity of stock for a product.
     * Uses optimistic locking (@Version) and retries up to 3 times on conflict.
     *
     * @param productId the unique product identifier
     * @param quantity  the number of units to reserve (must be >= 1)
     * @return updated InventoryResponse after reservation
     * @throws InventoryNotFoundException if no inventory record exists
     * @throws InsufficientStockException if available stock is less than requested quantity
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    @Retryable(
            retryFor = ObjectOptimisticLockingFailureException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 100, multiplier = 2.0)
    )
    public InventoryResponse reserveStock(String productId, Integer quantity) {
        log.info("Reserving {} units for productId: {}", quantity, productId);

        Inventory inventory = inventoryRepository.findById(productId)
                .orElseThrow(() -> new InventoryNotFoundException(productId));

        if (inventory.getAvailableStock() < quantity) {
            log.warn("Insufficient stock for productId: {}. Requested: {}, Available: {}",
                    productId, quantity, inventory.getAvailableStock());
            throw new InsufficientStockException(productId, quantity, inventory.getAvailableStock());
        }

        inventory.setAvailableStock(inventory.getAvailableStock() - quantity);
        inventory.setReservedStock(inventory.getReservedStock() + quantity);

        Inventory saved = inventoryRepository.save(inventory);
        log.info("Stock reserved successfully for productId: {}. New availableStock: {}, reservedStock: {}",
                productId, saved.getAvailableStock(), saved.getReservedStock());

        return InventoryResponse.fromEntity(saved);
    }

    /**
     * Releases previously reserved stock back to available for a product.
     * This is typically called when an order is cancelled.
     *
     * @param productId the unique product identifier
     * @param quantity  the number of units to release
     * @return updated InventoryResponse after release
     * @throws InventoryNotFoundException if no inventory record exists
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    @Retryable(
            retryFor = ObjectOptimisticLockingFailureException.class,
            maxAttempts = 3,
            backoff = @Backoff(delay = 100, multiplier = 2.0)
    )
    public InventoryResponse releaseStock(String productId, Integer quantity) {
        log.info("Releasing {} units for productId: {}", quantity, productId);

        Inventory inventory = inventoryRepository.findById(productId)
                .orElseThrow(() -> new InventoryNotFoundException(productId));

        int currentReserved = inventory.getReservedStock();
        int quantityToRelease = Math.min(quantity, currentReserved);

        inventory.setReservedStock(currentReserved - quantityToRelease);
        inventory.setAvailableStock(inventory.getAvailableStock() + quantityToRelease);

        Inventory saved = inventoryRepository.save(inventory);
        log.info("Stock released successfully for productId: {}. New availableStock: {}, reservedStock: {}",
                productId, saved.getAvailableStock(), saved.getReservedStock());

        return InventoryResponse.fromEntity(saved);
    }

    /**
     * Handles an incoming OrderCancelledEvent by releasing the reserved stock.
     *
     * @param event the OrderCancelledEvent containing orderId, productId, and quantity
     */
    public void handleOrderCancelled(OrderCancelledEvent event) {
        log.info("Handling OrderCancelledEvent for orderId: {}, productId: {}, quantity: {}",
                event.getOrderId(), event.getProductId(), event.getQuantity());
        releaseStock(event.getProductId(), event.getQuantity());
    }
}
