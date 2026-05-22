package com.supplychain.notificationservice.controller;

import com.supplychain.notificationservice.dto.ApiResponse;
import com.supplychain.notificationservice.dto.NotificationResponse;
import com.supplychain.notificationservice.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Endpoints for querying customer notifications")
public class NotificationController {

    private final NotificationService notificationService;

    // -----------------------------------------------------------------------
    // GET /api/v1/notifications/{customerId}
    // -----------------------------------------------------------------------

    @Operation(
            summary = "Get all notifications for a customer",
            description = "Returns all notifications for the specified customer ID, " +
                    "ordered by timestamp descending (newest first)."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Notifications retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = NotificationResponse.class))
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid customer ID supplied",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiResponse.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "500",
                    description = "Internal server error",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiResponse.class))
            )
    })
    @GetMapping("/{customerId}")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getNotificationsForCustomer(
            @Parameter(description = "Customer ID to retrieve notifications for", required = true, example = "CUST-001")
            @PathVariable String customerId) {

        log.info("GET /api/v1/notifications/{} - fetching notifications", customerId);

        if (customerId == null || customerId.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Customer ID must not be blank", 400));
        }

        List<NotificationResponse> notifications =
                notificationService.getNotificationsForCustomer(customerId);

        String message = notifications.isEmpty()
                ? "No notifications found for customer: " + customerId
                : "Notifications retrieved successfully for customer: " + customerId;

        log.info("Returning {} notification(s) for customerId={}", notifications.size(), customerId);

        return ResponseEntity.ok(ApiResponse.success(notifications, message));
    }

    // -----------------------------------------------------------------------
    // GET /api/v1/notifications/{customerId}/count
    // -----------------------------------------------------------------------

    @Operation(
            summary = "Get notification count for a customer",
            description = "Returns the total number of notifications stored for the specified customer ID, " +
                    "along with the count of undelivered (unread) notifications."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Notification count retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ApiResponse.class)
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid customer ID supplied",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiResponse.class))
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "500",
                    description = "Internal server error",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiResponse.class))
            )
    })
    @GetMapping("/{customerId}/count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getNotificationCount(
            @Parameter(description = "Customer ID to count notifications for", required = true, example = "CUST-001")
            @PathVariable String customerId) {

        log.info("GET /api/v1/notifications/{}/count - fetching notification count", customerId);

        if (customerId == null || customerId.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Customer ID must not be blank", 400));
        }

        long totalCount       = notificationService.getNotificationCountForCustomer(customerId);
        long undeliveredCount = notificationService.getUndeliveredCountForCustomer(customerId);

        Map<String, Long> counts = Map.of(
                "total",       totalCount,
                "undelivered", undeliveredCount,
                "delivered",   totalCount - undeliveredCount
        );

        log.info("Notification count for customerId={}: total={}, undelivered={}",
                customerId, totalCount, undeliveredCount);

        return ResponseEntity.ok(ApiResponse.success(counts,
                "Notification count retrieved successfully for customer: " + customerId));
    }

    // -----------------------------------------------------------------------
    // GET /api/v1/notifications/{customerId}/event/{eventType}
    // -----------------------------------------------------------------------

    @Operation(
            summary = "Get notifications for a customer filtered by event type",
            description = "Returns all notifications for the specified customer filtered by event type " +
                    "(e.g. ORDER_CREATED, ORDER_SHIPPED)."
    )
    @ApiResponses(value = {
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "200",
                    description = "Filtered notifications retrieved successfully",
                    content = @Content(
                            mediaType = "application/json",
                            array = @ArraySchema(schema = @Schema(implementation = NotificationResponse.class))
                    )
            ),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(
                    responseCode = "400",
                    description = "Invalid customer ID or event type",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = ApiResponse.class))
            )
    })
    @GetMapping("/{customerId}/event/{eventType}")
    public ResponseEntity<ApiResponse<List<NotificationResponse>>> getNotificationsByEventType(
            @Parameter(description = "Customer ID", required = true, example = "CUST-001")
            @PathVariable String customerId,
            @Parameter(description = "Event type filter", required = true,
                    example = "ORDER_CREATED",
                    schema = @Schema(allowableValues = {"ORDER_CREATED", "ORDER_SHIPPED"}))
            @PathVariable String eventType) {

        log.info("GET /api/v1/notifications/{}/event/{} - fetching by event type",
                customerId, eventType);

        if (customerId == null || customerId.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Customer ID must not be blank", 400));
        }
        if (eventType == null || eventType.isBlank()) {
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error("Event type must not be blank", 400));
        }

        // Re-use the repository through the service — get all for customer then filter,
        // or simply use the eventType endpoint
        List<NotificationResponse> all =
                notificationService.getNotificationsForCustomer(customerId);

        List<NotificationResponse> filtered = all.stream()
                .filter(n -> eventType.equalsIgnoreCase(n.getEventType()))
                .toList();

        String message = String.format(
                "Found %d notification(s) of type '%s' for customer '%s'",
                filtered.size(), eventType.toUpperCase(), customerId);

        log.info(message);

        return ResponseEntity.ok(ApiResponse.success(filtered, message));
    }

    // -----------------------------------------------------------------------
    // GET /api/v1/notifications/health
    // -----------------------------------------------------------------------

    @Operation(
            summary = "Health check for the notification controller",
            description = "Simple liveness probe endpoint for the Notification REST layer."
    )
    @GetMapping("/health")
    public ResponseEntity<ApiResponse<String>> health() {
        return ResponseEntity.ok(ApiResponse.success("Notification Service is running", "OK"));
    }
}
