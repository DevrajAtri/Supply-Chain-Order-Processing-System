package com.supplychain.orderservice.config;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Rate limiting configuration using Bucket4j.
 * Provides a per-customer rate limiter map allowing 100 requests per minute per customer.
 */
@Configuration
public class RateLimitConfig {

    /**
     * The maximum number of requests allowed per minute per customer.
     */
    public static final long MAX_REQUESTS_PER_MINUTE = 100;

    /**
     * Creates a new Bucket configured to allow 100 tokens per minute.
     * This is used as a factory method for creating per-customer rate limiters.
     *
     * @return a new Bucket4j Bucket instance
     */
    public static Bucket createNewBucket() {
        Bandwidth limit = Bandwidth.classic(
                MAX_REQUESTS_PER_MINUTE,
                Refill.greedy(MAX_REQUESTS_PER_MINUTE, Duration.ofMinutes(1))
        );
        return Bucket.builder()
                .addLimit(limit)
                .build();
    }

    /**
     * Provides a thread-safe map of Bucket instances keyed by customer ID or IP address.
     * Each customer gets their own rate limiter allowing 100 requests per minute.
     *
     * @return a ConcurrentHashMap of rate limiters
     */
    @Bean
    public ConcurrentHashMap<String, Bucket> rateLimiters() {
        return new ConcurrentHashMap<>();
    }
}
