package com.supplychain.inventoryservice.controller;

import com.supplychain.inventoryservice.dto.ApiResponse;
import com.supplychain.inventoryservice.dto.InventoryResponse;
import com.supplychain.inventoryservice.dto.ReserveRequest;
import com.supplychain.inventoryservice.service.InventoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/inventory")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Inventory", description = "APIs for managing product inventory levels")
public class InventoryController {

    private final InventoryService inventoryService;

    /**
     * GET /api/v1/inventory/{productId}
     * Retrieves current inventory details for a specific product.
     */
    @GetMapping("/{productId}")
    @Operation(
            summary = "Get inventory by product ID",
            description = "Returns current stock levels (available, reserved, total) for the specified product.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Inventory retrieved successfully",
                    content = @Content(schema = @Schema(implementation = InventoryResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Product not found in inventory")
    })
    public ResponseEntity<ApiResponse<InventoryResponse>> getInventory(
            @Parameter(description = "The unique product identifier", required = true, example = "PROD-001")
            @PathVariable String productId) {
        log.info("GET /api/v1/inventory/{}", productId);
        InventoryResponse response = inventoryService.getInventory(productId);
        return ResponseEntity.ok(ApiResponse.success(response, "Inventory retrieved successfully"));
    }

    /**
     * PUT /api/v1/inventory/{productId}/reserve
     * Reserves stock for the specified product and quantity.
     */
    @PutMapping("/{productId}/reserve")
    @Operation(
            summary = "Reserve stock for a product",
            description = "Reserves the specified quantity of a product. Returns 409 if available stock is insufficient.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Stock reserved successfully",
                    content = @Content(schema = @Schema(implementation = InventoryResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid request body (quantity < 1 or missing)"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Product not found in inventory"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "409",
                    description = "Insufficient stock available")
    })
    public ResponseEntity<ApiResponse<InventoryResponse>> reserveStock(
            @Parameter(description = "The unique product identifier", required = true, example = "PROD-001")
            @PathVariable String productId,
            @Valid @RequestBody ReserveRequest request) {
        log.info("PUT /api/v1/inventory/{}/reserve - quantity: {}", productId, request.getQuantity());
        InventoryResponse response = inventoryService.reserveStock(productId, request.getQuantity());
        return ResponseEntity.ok(ApiResponse.success(response,
                String.format("Successfully reserved %d units for productId: %s",
                        request.getQuantity(), productId)));
    }

    /**
     * PUT /api/v1/inventory/{productId}/release
     * Releases previously reserved stock back to available.
     */
    @PutMapping("/{productId}/release")
    @Operation(
            summary = "Release reserved stock for a product",
            description = "Releases the specified quantity from reserved stock back to available stock. "
                    + "Typically called when an order is cancelled.")
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Stock released successfully",
                    content = @Content(schema = @Schema(implementation = InventoryResponse.class))),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid quantity parameter"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "404",
                    description = "Product not found in inventory")
    })
    public ResponseEntity<ApiResponse<InventoryResponse>> releaseStock(
            @Parameter(description = "The unique product identifier", required = true, example = "PROD-001")
            @PathVariable String productId,
            @Parameter(description = "The number of units to release back to available", required = true, example = "5")
            @RequestParam Integer quantity) {
        log.info("PUT /api/v1/inventory/{}/release - quantity: {}", productId, quantity);
        InventoryResponse response = inventoryService.releaseStock(productId, quantity);
        return ResponseEntity.ok(ApiResponse.success(response,
                String.format("Successfully released %d units for productId: %s", quantity, productId)));
    }
}
