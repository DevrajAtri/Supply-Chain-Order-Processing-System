package com.supplychain.notificationservice.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notifications_recipient_id", columnList = "recipientId"),
        @Index(name = "idx_notifications_event_type", columnList = "eventType"),
        @Index(name = "idx_notifications_order_id", columnList = "orderId"),
        @Index(name = "idx_notifications_timestamp", columnList = "timestamp")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "recipient_id", nullable = false)
    private String recipientId;

    @Column(name = "message", length = 1000, nullable = false)
    private String message;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "order_id")
    private String orderId;

    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp;

    @Column(name = "delivered", nullable = false)
    private boolean delivered;

    @PrePersist
    protected void onCreate() {
        if (this.timestamp == null) {
            this.timestamp = LocalDateTime.now();
        }
        this.delivered = false;
    }
}
