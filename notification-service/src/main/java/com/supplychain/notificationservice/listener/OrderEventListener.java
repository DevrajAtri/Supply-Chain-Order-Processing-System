package com.supplychain.notificationservice.listener;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.rabbitmq.client.Channel;
import com.supplychain.notificationservice.config.RabbitMQConfig;
import com.supplychain.notificationservice.event.OrderCreatedEvent;
import com.supplychain.notificationservice.event.OrderShippedEvent;
import com.supplychain.notificationservice.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * RabbitMQ listener that consumes messages from the notification queue.
 *
 * <p>Both ORDER_CREATED and ORDER_SHIPPED events arrive on the same queue
 * (notification.queue). The listener inspects the "eventType" field inside
 * the JSON payload to determine which handler to invoke.
 *
 * <p>Manual acknowledgement is used: the message is ack-ed on successful
 * processing and nack-ed (without requeue) on any failure so that it is
 * forwarded to the dead-letter queue for investigation.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderEventListener {

    private static final String EVENT_ORDER_CREATED = "ORDER_CREATED";
    private static final String EVENT_ORDER_SHIPPED  = "ORDER_SHIPPED";

    private final NotificationService notificationService;

    // ObjectMapper with JavaTimeModule to handle LocalDateTime deserialization
    private final ObjectMapper objectMapper = new ObjectMapper()
            .registerModule(new JavaTimeModule());

    /**
     * Main listener method for the notification queue.
     *
     * @param message the raw AMQP message (used for manual ack/nack)
     * @param channel the AMQP channel (used to send ack/nack)
     */
    @RabbitListener(
            queues = RabbitMQConfig.NOTIFICATION_QUEUE,
            containerFactory = "rabbitListenerContainerFactory"
    )
    public void handleOrderEvent(Message message, Channel channel) {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        String body = new String(message.getBody(), StandardCharsets.UTF_8);

        log.info("Received message on notification.queue | deliveryTag={} | body={}",
                deliveryTag, body);

        try {
            // Step 1: Parse the raw JSON to inspect the discriminator field
            JsonNode root = objectMapper.readTree(body);
            String eventType = resolveEventType(root, message);

            if (eventType == null) {
                log.error("Unable to determine eventType from message. Nacking message | deliveryTag={}",
                        deliveryTag);
                nackMessage(channel, deliveryTag, false);
                return;
            }

            // Step 2: Dispatch to the appropriate handler
            switch (eventType.toUpperCase()) {
                case EVENT_ORDER_CREATED -> handleOrderCreated(root, channel, deliveryTag);
                case EVENT_ORDER_SHIPPED  -> handleOrderShipped(root, channel, deliveryTag);
                default -> {
                    log.warn("Unknown eventType='{}' received. Nacking message | deliveryTag={}",
                            eventType, deliveryTag);
                    nackMessage(channel, deliveryTag, false);
                }
            }

        } catch (Exception ex) {
            log.error("Unexpected error processing message | deliveryTag={} | error={}",
                    deliveryTag, ex.getMessage(), ex);
            nackMessage(channel, deliveryTag, false);
        }
    }

    // -----------------------------------------------------------------------
    // Private helper methods
    // -----------------------------------------------------------------------

    /**
     * Resolves the event type from the message body or AMQP message headers.
     *
     * <p>Strategy:
     * <ol>
     *   <li>Look for an "eventType" field in the JSON body.</li>
     *   <li>Fall back to the "x-event-type" AMQP message header.</li>
     *   <li>Fall back to the RabbitMQ routing key embedded in the message properties.</li>
     * </ol>
     */
    private String resolveEventType(JsonNode root, Message message) {
        // 1) Check JSON body field
        if (root.has("eventType") && !root.get("eventType").isNull()) {
            String eventType = root.get("eventType").asText();
            if (!eventType.isBlank()) {
                log.debug("EventType resolved from JSON body: {}", eventType);
                return eventType;
            }
        }

        // 2) Check AMQP message header "x-event-type"
        Object headerEventType = message.getMessageProperties().getHeaders().get("x-event-type");
        if (headerEventType != null && !headerEventType.toString().isBlank()) {
            log.debug("EventType resolved from header: {}", headerEventType);
            return headerEventType.toString();
        }

        // 3) Derive from routing key (order.created -> ORDER_CREATED, order.shipped -> ORDER_SHIPPED)
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        if (routingKey != null) {
            if (routingKey.contains("created")) {
                log.debug("EventType derived from routing key '{}': ORDER_CREATED", routingKey);
                return EVENT_ORDER_CREATED;
            } else if (routingKey.contains("shipped")) {
                log.debug("EventType derived from routing key '{}': ORDER_SHIPPED", routingKey);
                return EVENT_ORDER_SHIPPED;
            }
        }

        log.warn("Could not resolve eventType from body, headers, or routing key. routingKey={}",
                routingKey);
        return null;
    }

    /**
     * Deserializes the JSON node as an {@link OrderCreatedEvent} and delegates
     * to the {@link NotificationService}.
     */
    private void handleOrderCreated(JsonNode root, Channel channel, long deliveryTag) {
        try {
            OrderCreatedEvent event = objectMapper.treeToValue(root, OrderCreatedEvent.class);

            if (event.getOrderId() == null || event.getCustomerId() == null) {
                log.error("ORDER_CREATED event missing required fields (orderId or customerId). " +
                        "Nacking | deliveryTag={}", deliveryTag);
                nackMessage(channel, deliveryTag, false);
                return;
            }

            log.info("Handling ORDER_CREATED | orderId={} | customerId={}",
                    event.getOrderId(), event.getCustomerId());

            notificationService.processOrderCreated(event);
            ackMessage(channel, deliveryTag);

        } catch (Exception ex) {
            log.error("Error handling ORDER_CREATED event | deliveryTag={} | error={}",
                    deliveryTag, ex.getMessage(), ex);
            nackMessage(channel, deliveryTag, false);
        }
    }

    /**
     * Deserializes the JSON node as an {@link OrderShippedEvent} and delegates
     * to the {@link NotificationService}.
     */
    private void handleOrderShipped(JsonNode root, Channel channel, long deliveryTag) {
        try {
            OrderShippedEvent event = objectMapper.treeToValue(root, OrderShippedEvent.class);

            if (event.getOrderId() == null || event.getCustomerId() == null) {
                log.error("ORDER_SHIPPED event missing required fields (orderId or customerId). " +
                        "Nacking | deliveryTag={}", deliveryTag);
                nackMessage(channel, deliveryTag, false);
                return;
            }

            log.info("Handling ORDER_SHIPPED | orderId={} | customerId={} | shippedAt={}",
                    event.getOrderId(), event.getCustomerId(), event.getShippedAt());

            notificationService.processOrderShipped(event);
            ackMessage(channel, deliveryTag);

        } catch (Exception ex) {
            log.error("Error handling ORDER_SHIPPED event | deliveryTag={} | error={}",
                    deliveryTag, ex.getMessage(), ex);
            nackMessage(channel, deliveryTag, false);
        }
    }

    /**
     * Sends a positive acknowledgement for the message.
     */
    private void ackMessage(Channel channel, long deliveryTag) {
        try {
            channel.basicAck(deliveryTag, false);
            log.debug("Message acknowledged | deliveryTag={}", deliveryTag);
        } catch (IOException ex) {
            log.error("Failed to acknowledge message | deliveryTag={} | error={}",
                    deliveryTag, ex.getMessage(), ex);
        }
    }

    /**
     * Sends a negative acknowledgement for the message.
     *
     * @param requeue {@code true} to requeue the message; {@code false} to route to DLX
     */
    private void nackMessage(Channel channel, long deliveryTag, boolean requeue) {
        try {
            channel.basicNack(deliveryTag, false, requeue);
            log.warn("Message nacked | deliveryTag={} | requeue={}", deliveryTag, requeue);
        } catch (IOException ex) {
            log.error("Failed to nack message | deliveryTag={} | error={}",
                    deliveryTag, ex.getMessage(), ex);
        }
    }
}
