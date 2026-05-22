package com.supplychain.orderservice.event;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Event published when an order is shipped.
 * Consumed by the Notification Service to inform the customer of shipment.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class OrderShippedEvent {

    private Long orderId;
    private String customerId;
    private LocalDateTime shippedAt;
}
