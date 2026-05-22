package com.supplychain.orderservice.service;

import com.supplychain.orderservice.client.InventoryClient;
import com.supplychain.orderservice.config.RabbitMQConfig;
import com.supplychain.orderservice.config.RateLimitConfig;
import com.supplychain.orderservice.dto.CreateOrderRequest;
import com.supplychain.orderservice.dto.OrderResponse;
import com.supplychain.orderservice.entity.Order;
import com.supplychain.orderservice.entity.OrderStatus;
import com.supplychain.orderservice.event.OrderCancelledEvent;
import com.supplychain.orderservice.event.OrderCreatedEvent;
import com.supplychain.orderservice.event.OrderShippedEvent;
import com.supplychain.orderservice.exception.OrderNotFoundException;
import com.supplychain.orderservice.exception.RateLimitExceededException;
import com.supplychain.orderservice.repository.OrderRepository;
import io.github.bucket4j.Bucket;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * Core business logic service for order management.
 * Handles order creation, retrieval, status updates, rate limiting, and event publishing.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderService {

    private final OrderRepository orderRepository;
    private final InventoryClient inventoryClient;
    private final RabbitTemplate rabbitTemplate;
    private final ConcurrentHashMap<String, Bucket> rateLimiters;

    /**
     * Creates a new order with the provided request details.
     * <p>
     * Flow:
     * 1. Check per-customer rate limit (100 req/min)
     * 2. Call inventory service to reserve stock (circuit breaker protected)
     * 3. Set status CONFIRMED if reservation succeeded, PENDING otherwise
     * 4. Persist the order to the database
     * 5. Publish OrderCreatedEvent to RabbitMQ if confirmed
     *
     * @param request the order creation request
     * @return the persisted order as an OrderResponse DTO
     * @throws RateLimitExceededException if customer has exceeded rate limit
     */
    @Transactional
    public OrderResponse createOrder(CreateOrderRequest request) {
        // 1. Rate limiting check per customer
        Bucket bucket = rateLimiters.computeIfAbsent(
                request.getCustomerId(),
                id -> RateLimitConfig.createNewBucket()
        );

        if (!bucket.tryConsume(1)) {
            log.warn("Rate limit exceeded for customerId={}", request.getCustomerId());
            throw new RateLimitExceededException(request.getCustomerId());
        }

        log.info("Creating order for customerId={}, productId={}, quantity={}",
                request.getCustomerId(), request.getProductId(), request.getQuantity());

        // 2. Attempt inventory reservation via circuit-breaker-protected client
        boolean inventoryReserved = false;
        try {
            inventoryReserved = inventoryClient.reserveInventory(
                    request.getProductId(),
                    request.getQuantity()
            );
        } catch (Exception ex) {
            log.warn("Inventory reservation failed for productId={}: {}",
                    request.getProductId(), ex.getMessage());
        }

        // 3. Build and persist the order
        Order order = Order.builder()
                .customerId(request.getCustomerId())
                .productId(request.getProductId())
                .quantity(request.getQuantity())
                .status(inventoryReserved ? OrderStatus.CONFIRMED : OrderStatus.PENDING)
                .build();

        Order savedOrder = orderRepository.save(order);
        log.info("Order saved with id={}, status={}", savedOrder.getId(), savedOrder.getStatus());

        // 4. Publish event only when confirmed (inventory successfully reserved)
        if (inventoryReserved) {
            OrderCreatedEvent event = new OrderCreatedEvent(
                    savedOrder.getId(),
                    savedOrder.getCustomerId(),
                    savedOrder.getProductId(),
                    savedOrder.getQuantity(),
                    LocalDateTime.now()
            );

            try {
                rabbitTemplate.convertAndSend(
                        RabbitMQConfig.ORDERS_EXCHANGE,
                        RabbitMQConfig.ORDER_CREATED_ROUTING_KEY,
                        event
                );
                log.info("Published OrderCreatedEvent for orderId={}", savedOrder.getId());
            } catch (Exception ex) {
                log.error("Failed to publish OrderCreatedEvent for orderId={}: {}",
                        savedOrder.getId(), ex.getMessage());
                // Non-fatal: order is saved; event publishing failure is logged for retry
            }
        } else {
            log.info("Order id={} saved as PENDING - inventory reservation not confirmed", savedOrder.getId());
        }

        return OrderResponse.fromEntity(savedOrder);
    }

    /**
     * Retrieves a single order by its ID.
     *
     * @param id the order identifier
     * @return the order as an OrderResponse DTO
     * @throws OrderNotFoundException if no order exists with the given ID
     */
    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id) {
        log.debug("Fetching order with id={}", id);
        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));
        return OrderResponse.fromEntity(order);
    }

    /**
     * Retrieves all orders in the system.
     *
     * @return list of all orders as OrderResponse DTOs
     */
    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        log.debug("Fetching all orders");
        return orderRepository.findAll()
                .stream()
                .map(OrderResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Retrieves all orders belonging to a specific customer.
     *
     * @param customerId the customer identifier
     * @return list of the customer's orders as OrderResponse DTOs
     */
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByCustomer(String customerId) {
        log.debug("Fetching orders for customerId={}", customerId);
        return orderRepository.findByCustomerId(customerId)
                .stream()
                .map(OrderResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Updates the status of an existing order.
     * <p>
     * - If the new status is SHIPPED: publishes an OrderShippedEvent
     * - If the new status is CANCELLED: publishes an OrderCancelledEvent
     * - Uses optimistic locking; throws ObjectOptimisticLockingFailureException on conflict
     *
     * @param id     the order identifier
     * @param status the new status to apply
     * @return the updated order as an OrderResponse DTO
     * @throws OrderNotFoundException                  if no order exists with the given ID
     * @throws ObjectOptimisticLockingFailureException if a concurrent modification conflict occurs
     */
    @Transactional
    public OrderResponse updateStatus(Long id, OrderStatus status) {
        log.info("Updating status for orderId={} to {}", id, status);

        Order order = orderRepository.findById(id)
                .orElseThrow(() -> new OrderNotFoundException(id));

        OrderStatus previousStatus = order.getStatus();
        order.setStatus(status);

        Order updatedOrder;
        try {
            updatedOrder = orderRepository.save(order);
        } catch (ObjectOptimisticLockingFailureException ex) {
            log.error("Optimistic locking conflict for orderId={}: {}", id, ex.getMessage());
            throw ex;
        }

        log.info("Order id={} status changed from {} to {}", id, previousStatus, status);

        // Publish domain events based on the new status
        if (OrderStatus.SHIPPED.equals(status)) {
            publishShippedEvent(updatedOrder);
        } else if (OrderStatus.CANCELLED.equals(status)) {
            publishCancelledEvent(updatedOrder);
        }

        return OrderResponse.fromEntity(updatedOrder);
    }

    // -------------------------------------------------------------------------
    // Private helper methods
    // -------------------------------------------------------------------------

    private void publishShippedEvent(Order order) {
        OrderShippedEvent event = new OrderShippedEvent(
                order.getId(),
                order.getCustomerId(),
                LocalDateTime.now()
        );

        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.ORDERS_EXCHANGE,
                    RabbitMQConfig.ORDER_SHIPPED_ROUTING_KEY,
                    event
            );
            log.info("Published OrderShippedEvent for orderId={}", order.getId());
        } catch (Exception ex) {
            log.error("Failed to publish OrderShippedEvent for orderId={}: {}",
                    order.getId(), ex.getMessage());
        }
    }

    private void publishCancelledEvent(Order order) {
        OrderCancelledEvent event = new OrderCancelledEvent(
                order.getId(),
                order.getProductId(),
                order.getQuantity(),
                LocalDateTime.now()
        );

        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.ORDERS_EXCHANGE,
                    RabbitMQConfig.ORDER_CANCELLED_ROUTING_KEY,
                    event
            );
            log.info("Published OrderCancelledEvent for orderId={}", order.getId());
        } catch (Exception ex) {
            log.error("Failed to publish OrderCancelledEvent for orderId={}: {}",
                    order.getId(), ex.getMessage());
        }
    }
}
