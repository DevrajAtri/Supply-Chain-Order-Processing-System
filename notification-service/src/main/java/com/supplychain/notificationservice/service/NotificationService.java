package com.supplychain.notificationservice.service;

import com.supplychain.notificationservice.dto.NotificationResponse;
import com.supplychain.notificationservice.entity.Notification;
import com.supplychain.notificationservice.event.OrderCreatedEvent;
import com.supplychain.notificationservice.event.OrderShippedEvent;
import com.supplychain.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final String EVENT_ORDER_CREATED = "ORDER_CREATED";
    private static final String EVENT_ORDER_SHIPPED  = "ORDER_SHIPPED";
    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final NotificationRepository notificationRepository;

    /**
     * Processes an ORDER_CREATED event by building and persisting a confirmation
     * notification for the customer.
     *
     * @param event the OrderCreatedEvent received from RabbitMQ
     * @return the persisted Notification entity
     */
    @Transactional
    public Notification processOrderCreated(OrderCreatedEvent event) {
        log.info("Processing ORDER_CREATED event for orderId={}, customerId={}",
                event.getOrderId(), event.getCustomerId());

        String message = String.format(
                "Your order #%d for product %s (qty: %d) has been confirmed.",
                event.getOrderId(),
                event.getProductId(),
                event.getQuantity()
        );

        Notification notification = Notification.builder()
                .recipientId(event.getCustomerId())
                .message(message)
                .eventType(EVENT_ORDER_CREATED)
                .orderId(String.valueOf(event.getOrderId()))
                .build();

        Notification saved = notificationRepository.save(notification);
        log.info("ORDER_CREATED notification persisted with id={} for customerId={}",
                saved.getId(), event.getCustomerId());
        return saved;
    }

    /**
     * Processes an ORDER_SHIPPED event by building and persisting a shipment
     * notification for the customer.
     *
     * @param event the OrderShippedEvent received from RabbitMQ
     * @return the persisted Notification entity
     */
    @Transactional
    public Notification processOrderShipped(OrderShippedEvent event) {
        log.info("Processing ORDER_SHIPPED event for orderId={}, customerId={}",
                event.getOrderId(), event.getCustomerId());

        String shippedDate = (event.getShippedAt() != null)
                ? event.getShippedAt().format(DATE_FORMATTER)
                : "N/A";

        String message = String.format(
                "Your order #%d has been shipped on %s.",
                event.getOrderId(),
                shippedDate
        );

        Notification notification = Notification.builder()
                .recipientId(event.getCustomerId())
                .message(message)
                .eventType(EVENT_ORDER_SHIPPED)
                .orderId(String.valueOf(event.getOrderId()))
                .build();

        Notification saved = notificationRepository.save(notification);
        log.info("ORDER_SHIPPED notification persisted with id={} for customerId={}",
                saved.getId(), event.getCustomerId());
        return saved;
    }

    /**
     * Retrieves all notifications for a given customer, ordered by timestamp descending.
     *
     * @param customerId the customer ID to look up
     * @return list of NotificationResponse DTOs
     */
    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotificationsForCustomer(String customerId) {
        log.debug("Fetching notifications for customerId={}", customerId);
        List<Notification> notifications =
                notificationRepository.findByRecipientIdOrderByTimestampDesc(customerId);
        return notifications.stream()
                .map(NotificationResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Returns the total count of notifications for a given customer.
     *
     * @param customerId the customer ID
     * @return count of notifications
     */
    @Transactional(readOnly = true)
    public long getNotificationCountForCustomer(String customerId) {
        log.debug("Counting notifications for customerId={}", customerId);
        return notificationRepository.countByRecipientId(customerId);
    }

    /**
     * Returns the count of unread/undelivered notifications for a given customer.
     *
     * @param customerId the customer ID
     * @return count of undelivered notifications
     */
    @Transactional(readOnly = true)
    public long getUndeliveredCountForCustomer(String customerId) {
        log.debug("Counting undelivered notifications for customerId={}", customerId);
        return notificationRepository.countByRecipientIdAndDeliveredFalse(customerId);
    }

    /**
     * Retrieves all notifications of a particular event type.
     *
     * @param eventType the event type string
     * @return list of NotificationResponse DTOs
     */
    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotificationsByEventType(String eventType) {
        log.debug("Fetching notifications for eventType={}", eventType);
        List<Notification> notifications =
                notificationRepository.findByEventType(eventType);
        return notifications.stream()
                .map(NotificationResponse::fromEntity)
                .collect(Collectors.toList());
    }
}
