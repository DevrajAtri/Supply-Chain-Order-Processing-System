package com.supplychain.notificationservice.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Event published when an order has been shipped by the Shipping Service.
 * Consumed by the Notification Service to alert the customer.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class OrderShippedEvent {

    /**
     * The unique identifier of the shipped order.
     */
    @JsonProperty("orderId")
    private Long orderId;

    /**
     * The ID of the customer who placed the order.
     */
    @JsonProperty("customerId")
    private String customerId;

    /**
     * The timestamp when the order was shipped.
     */
    @JsonProperty("shippedAt")
    private LocalDateTime shippedAt;

    /**
     * Discriminator field used by the listener to route to the correct handler.
     * Value: "ORDER_SHIPPED"
     */
    @JsonProperty("eventType")
    private String eventType;
}
