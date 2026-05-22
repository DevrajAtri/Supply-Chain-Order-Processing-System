package com.supplychain.notificationservice.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Event published when a new order is created in the Order Service.
 * Consumed by Notification, Inventory, and potentially other services.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class OrderCreatedEvent {

    /**
     * The unique identifier of the order.
     */
    @JsonProperty("orderId")
    private Long orderId;

    /**
     * The ID of the customer who placed the order.
     */
    @JsonProperty("customerId")
    private String customerId;

    /**
     * The product SKU / product ID that was ordered.
     */
    @JsonProperty("productId")
    private String productId;

    /**
     * The quantity of the product ordered.
     */
    @JsonProperty("quantity")
    private Integer quantity;

    /**
     * The timestamp when the order was created.
     */
    @JsonProperty("timestamp")
    private LocalDateTime timestamp;

    /**
     * Discriminator field used by the listener to route to the correct handler.
     * Value: "ORDER_CREATED"
     */
    @JsonProperty("eventType")
    private String eventType;
}
