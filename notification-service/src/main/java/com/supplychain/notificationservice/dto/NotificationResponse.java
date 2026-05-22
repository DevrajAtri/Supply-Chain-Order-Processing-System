package com.supplychain.notificationservice.dto;

import com.supplychain.notificationservice.entity.Notification;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Notification response object")
public class NotificationResponse {

    @Schema(description = "Unique identifier of the notification", example = "1")
    private Long id;

    @Schema(description = "Recipient customer ID", example = "CUST-001")
    private String recipientId;

    @Schema(description = "Notification message content", example = "Your order #123 has been confirmed.")
    private String message;

    @Schema(description = "Event type that triggered the notification", example = "ORDER_CREATED")
    private String eventType;

    @Schema(description = "Order ID associated with this notification", example = "123")
    private String orderId;

    @Schema(description = "Timestamp when the notification was created")
    private LocalDateTime timestamp;

    @Schema(description = "Whether the notification has been delivered", example = "false")
    private boolean delivered;

    /**
     * Static factory method to map a Notification entity to a NotificationResponse DTO.
     *
     * @param notification the Notification entity to map
     * @return a fully populated NotificationResponse DTO
     */
    public static NotificationResponse fromEntity(Notification notification) {
        if (notification == null) {
            return null;
        }
        return NotificationResponse.builder()
                .id(notification.getId())
                .recipientId(notification.getRecipientId())
                .message(notification.getMessage())
                .eventType(notification.getEventType())
                .orderId(notification.getOrderId())
                .timestamp(notification.getTimestamp())
                .delivered(notification.isDelivered())
                .build();
    }
}
