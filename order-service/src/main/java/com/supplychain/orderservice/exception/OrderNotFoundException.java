package com.supplychain.orderservice.exception;

/**
 * Exception thrown when a requested order cannot be found in the system.
 */
public class OrderNotFoundException extends RuntimeException {

    private final Long orderId;

    /**
     * Creates an OrderNotFoundException for a given order ID.
     *
     * @param orderId the ID of the order that was not found
     */
    public OrderNotFoundException(Long orderId) {
        super("Order not found with id: " + orderId);
        this.orderId = orderId;
    }

    /**
     * Creates an OrderNotFoundException with a custom message.
     *
     * @param message the exception message
     */
    public OrderNotFoundException(String message) {
        super(message);
        this.orderId = null;
    }

    /**
     * Returns the order ID that was not found.
     *
     * @return the missing order's ID, or null if a custom message was used
     */
    public Long getOrderId() {
        return orderId;
    }
}
