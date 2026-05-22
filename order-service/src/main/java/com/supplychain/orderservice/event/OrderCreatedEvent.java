package com.supplychain.orderservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Event published when a new order is created.
 * Consumed by the Notification Service to send confirmation messages.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderCreatedEvent {

    private Long orderId;
    private String customerId;
    private String productId;
    private Integer quantity;
    private LocalDateTime timestamp;
}
