package com.supplychain.inventoryservice.listener;

import com.supplychain.inventoryservice.config.RabbitMQConfig;
import com.supplychain.inventoryservice.event.OrderCancelledEvent;
import com.supplychain.inventoryservice.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderEventListener {

    private final InventoryService inventoryService;

    /**
     * Listens on the inventory queue for OrderCancelledEvents.
     * When an order is cancelled, triggers a stock release in the inventory service.
     *
     * @param event the OrderCancelledEvent received from RabbitMQ
     */
    @RabbitListener(queues = RabbitMQConfig.INVENTORY_QUEUE)
    public void handleOrderCancelledEvent(OrderCancelledEvent event) {
        log.info("Received OrderCancelledEvent from queue '{}': orderId={}, productId={}, quantity={}",
                RabbitMQConfig.INVENTORY_QUEUE,
                event.getOrderId(),
                event.getProductId(),
                event.getQuantity());

        try {
            inventoryService.handleOrderCancelled(event);
            log.info("Successfully processed OrderCancelledEvent for orderId: {}", event.getOrderId());
        } catch (Exception ex) {
            log.error("Failed to process OrderCancelledEvent for orderId: {}. Error: {}",
                    event.getOrderId(), ex.getMessage(), ex);
            // Re-throw so that Spring AMQP can handle retries / DLQ routing
            throw ex;
        }
    }
}
