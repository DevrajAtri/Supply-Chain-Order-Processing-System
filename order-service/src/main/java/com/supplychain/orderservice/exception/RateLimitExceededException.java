package com.supplychain.orderservice.exception;

/**
 * Exception thrown when a customer exceeds their allowed rate limit.
 * Results in an HTTP 429 Too Many Requests response.
 */
public class RateLimitExceededException extends RuntimeException {

    private final String customerId;

    /**
     * Creates a RateLimitExceededException for a given customer.
     *
     * @param customerId the customer ID that exceeded the rate limit
     */
    public RateLimitExceededException(String customerId) {
        super("Rate limit exceeded for customer: " + customerId + ". Maximum 100 requests per minute allowed.");
        this.customerId = customerId;
    }

    /**
     * Creates a RateLimitExceededException with a custom message.
     *
     * @param customerId the customer ID
     * @param message    the custom message
     */
    public RateLimitExceededException(String customerId, String message) {
        super(message);
        this.customerId = customerId;
    }

    /**
     * Returns the customer ID that exceeded the rate limit.
     *
     * @return the customer ID
     */
    public String getCustomerId() {
        return customerId;
    }
}
