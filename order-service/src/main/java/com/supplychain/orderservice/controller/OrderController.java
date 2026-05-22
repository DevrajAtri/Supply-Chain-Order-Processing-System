package com.supplychain.orderservice.controller;

import com.supplychain.orderservice.dto.ApiResponse;
import com.supplychain.orderservice.dto.CreateOrderRequest;
import com.supplychain.orderservice.dto.OrderResponse;
import com.supplychain.orderservice.dto.UpdateStatusRequest;
import com.supplychain.orderservice.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller exposing order management endpoints.
 */
@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Orders", description = "Order management endpoints for the Supply Chain Order Processing System")
public class OrderController {

    private final OrderService orderService;

    /**
     * Creates a new order.
     *
     * @param request the order creation request body
     * @return 201 Created with the new order data
     */
    @PostMapping
    @Operation(
            summary = "Create a new order",
            description = "Creates a new order. Checks inventory availability via the Inventory Service and " +
                    "publishes an OrderCreatedEvent to RabbitMQ upon success. Rate limited to 100 requests/minute per customer."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "201",
                    description = "Order created successfully",
                    content = @Content(schema = @Schema(implementation = ApiResponse.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Validation error in request body"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "429",
                    description = "Rate limit exceeded"
            )
    })
    public ResponseEntity<ApiResponse<OrderResponse>> createOrder(
            @Valid @RequestBody CreateOrderRequest request) {
        log.info("POST /api/v1/orders - customerId={}, productId={}, quantity={}",
                request.getCustomerId(), request.getProductId(), request.getQuantity());

        OrderResponse created = orderService.createOrder(request);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "Order created successfully"));
    }

    /**
     * Retrieves an order by its ID.
     *
     * @param id the order identifier
     * @return 200 OK with the order data, or 404 if not found
     */
    @GetMapping("/{id}")
    @Operation(
            summary = "Get order by ID",
            description = "Retrieves a single order by its unique identifier."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Order found",
                    content = @Content(schema = @Schema(implementation = ApiResponse.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Order not found"
            )
    })
    public ResponseEntity<ApiResponse<OrderResponse>> getOrder(
            @Parameter(description = "Order ID", required = true, example = "1")
            @PathVariable Long id) {
        log.info("GET /api/v1/orders/{}", id);

        OrderResponse order = orderService.getOrder(id);
        return ResponseEntity.ok(ApiResponse.success(order));
    }

    /**
     * Retrieves all orders in the system.
     *
     * @return 200 OK with a list of all orders
     */
    @GetMapping
    @Operation(
            summary = "Get all orders",
            description = "Retrieves a list of all orders in the system."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
            responseCode = "200",
            description = "List of orders returned successfully"
    )
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getAllOrders() {
        log.info("GET /api/v1/orders");

        List<OrderResponse> orders = orderService.getAllOrders();
        return ResponseEntity.ok(ApiResponse.success(orders,
                "Retrieved " + orders.size() + " order(s)"));
    }

    /**
     * Updates the status of an existing order.
     *
     * @param id      the order identifier
     * @param request the status update request
     * @return 200 OK with the updated order, or 404 if not found
     */
    @PatchMapping("/{id}/status")
    @Operation(
            summary = "Update order status",
            description = "Updates the lifecycle status of an existing order. " +
                    "Publishing domain events: SHIPPED triggers OrderShippedEvent, " +
                    "CANCELLED triggers OrderCancelledEvent to release inventory."
    )
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Order status updated successfully"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid status value"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Order not found"
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Concurrent modification conflict (optimistic locking)"
            )
    })
    public ResponseEntity<ApiResponse<OrderResponse>> updateStatus(
            @Parameter(description = "Order ID", required = true, example = "1")
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request) {
        log.info("PATCH /api/v1/orders/{}/status - newStatus={}", id, request.getStatus());

        OrderResponse updated = orderService.updateStatus(id, request.getStatus());
        return ResponseEntity.ok(ApiResponse.success(updated,
                "Order status updated to " + request.getStatus()));
    }

    /**
     * Retrieves all orders for a specific customer.
     *
     * @param customerId the customer identifier
     * @return 200 OK with a list of the customer's orders
     */
    @GetMapping("/customer/{customerId}")
    @Operation(
            summary = "Get orders by customer ID",
            description = "Retrieves all orders belonging to a specific customer."
    )
    @io.swagger.v3.oas.annotations.responses.ApiResponse(
            responseCode = "200",
            description = "Customer orders returned successfully"
    )
    public ResponseEntity<ApiResponse<List<OrderResponse>>> getOrdersByCustomer(
            @Parameter(description = "Customer ID", required = true)
            @PathVariable String customerId) {
        log.info("GET /api/v1/orders/customer/{}", customerId);

        List<OrderResponse> orders = orderService.getOrdersByCustomer(customerId);
        return ResponseEntity.ok(ApiResponse.success(orders,
                "Retrieved " + orders.size() + " order(s) for customer " + customerId));
    }
}
