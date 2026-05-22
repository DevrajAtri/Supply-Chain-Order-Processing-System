package com.supplychain.orderservice.entity;

/**
 * Represents the lifecycle status of an order in the supply chain system.
 */
public enum OrderStatus {

    /**
     * Order has been received but not yet confirmed (inventory check pending).
     */
    PENDING,

    /**
     * Order has been confirmed and inventory has been reserved.
     */
    CONFIRMED,

    /**
     * Order has been cancelled and inventory reservation released.
     */
    CANCELLED,

    /**
     * Order has been shipped to the customer.
     */
    SHIPPED
}
