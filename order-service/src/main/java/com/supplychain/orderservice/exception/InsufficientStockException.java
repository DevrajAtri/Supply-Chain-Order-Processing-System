package com.supplychain.orderservice.exception;

/**
 * Exception thrown when there is insufficient stock in the inventory to fulfill an order.
 * Results in an HTTP 409 Conflict response.
 */
public class InsufficientStockException extends RuntimeException {

    private final String productId;
    private final Integer requested;
    private final Integer available;

    /**
     * Creates an InsufficientStockException with product details.
     *
     * @param productId the product identifier
     * @param requested the quantity that was requested
     * @param available the quantity currently available
     */
    public InsufficientStockException(String productId, Integer requested, Integer available) {
        super(String.format(
                "Insufficient stock for product '%s': requested=%d, available=%d",
                productId, requested, available
        ));
        this.productId = productId;
        this.requested = requested;
        this.available = available;
    }

    /**
     * Creates an InsufficientStockException with a custom message.
     *
     * @param message the exception message
     */
    public InsufficientStockException(String message) {
        super(message);
        this.productId = null;
        this.requested = null;
        this.available = null;
    }

    /**
     * Returns the product ID for which stock was insufficient.
     */
    public String getProductId() {
        return productId;
    }

    /**
     * Returns the quantity that was requested.
     */
    public Integer getRequested() {
        return requested;
    }

    /**
     * Returns the quantity that was available.
     */
    public Integer getAvailable() {
        return available;
    }
}
