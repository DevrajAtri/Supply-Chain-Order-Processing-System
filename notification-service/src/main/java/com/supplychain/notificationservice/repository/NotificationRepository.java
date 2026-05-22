package com.supplychain.notificationservice.repository;

import com.supplychain.notificationservice.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {

    /**
     * Find all notifications for a given recipient ID.
     *
     * @param recipientId the customer/recipient ID
     * @return list of notifications for that recipient
     */
    List<Notification> findByRecipientId(String recipientId);

    /**
     * Find all notifications for a given recipient, ordered by timestamp descending (newest first).
     *
     * @param recipientId the customer/recipient ID
     * @return list of notifications sorted by timestamp descending
     */
    List<Notification> findByRecipientIdOrderByTimestampDesc(String recipientId);

    /**
     * Find all notifications of a specific event type.
     *
     * @param eventType the event type string (e.g. "ORDER_CREATED", "ORDER_SHIPPED")
     * @return list of notifications matching the event type
     */
    List<Notification> findByEventType(String eventType);

    /**
     * Find all notifications for a recipient filtered by event type.
     *
     * @param recipientId the customer/recipient ID
     * @param eventType   the event type to filter by
     * @return list of notifications for the recipient with that event type
     */
    List<Notification> findByRecipientIdAndEventType(String recipientId, String eventType);

    /**
     * Count notifications for a specific recipient.
     *
     * @param recipientId the customer/recipient ID
     * @return count of notifications
     */
    long countByRecipientId(String recipientId);

    /**
     * Count undelivered notifications for a specific recipient.
     *
     * @param recipientId the customer/recipient ID
     * @return count of undelivered notifications
     */
    long countByRecipientIdAndDeliveredFalse(String recipientId);

    /**
     * Find notifications for a recipient within a time range, ordered by timestamp descending.
     *
     * @param recipientId the customer/recipient ID
     * @param start       start of the time range
     * @param end         end of the time range
     * @return list of notifications within the time range
     */
    @Query("SELECT n FROM Notification n WHERE n.recipientId = :recipientId " +
            "AND n.timestamp BETWEEN :start AND :end ORDER BY n.timestamp DESC")
    List<Notification> findByRecipientIdAndTimestampBetween(
            @Param("recipientId") String recipientId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    /**
     * Find all notifications for a specific order ID.
     *
     * @param orderId the order ID
     * @return list of notifications for that order
     */
    List<Notification> findByOrderId(String orderId);
}
