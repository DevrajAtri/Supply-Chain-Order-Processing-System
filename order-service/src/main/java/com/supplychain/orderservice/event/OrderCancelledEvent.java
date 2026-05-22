package com.supplychain.orderservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Event published when an order is cancelled.
 * Consumed by the Inventory Service to release the reserved stock.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderCancelledEvent {

    private Long orderId;
    private String productId;
    private Integer quantity;
    private LocalDateTime cancelledAt;
}
