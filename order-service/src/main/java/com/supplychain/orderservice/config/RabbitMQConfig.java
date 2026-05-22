package com.supplychain.orderservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ configuration defining exchanges, queues, and bindings
 * for the Order Service event-driven architecture.
 */
@Configuration
public class RabbitMQConfig {

    // Exchange name
    public static final String ORDERS_EXCHANGE = "orders.exchange";

    // Queue names
    public static final String INVENTORY_QUEUE = "inventory.queue";
    public static final String NOTIFICATION_QUEUE = "notification.queue";

    // Routing keys
    public static final String ORDER_CREATED_ROUTING_KEY = "order.created";
    public static final String ORDER_SHIPPED_ROUTING_KEY = "order.shipped";
    public static final String ORDER_CANCELLED_ROUTING_KEY = "order.cancelled";

    /**
     * Declares the main topic exchange for all order-related events.
     */
    @Bean
    public TopicExchange ordersExchange() {
        return ExchangeBuilder
                .topicExchange(ORDERS_EXCHANGE)
                .durable(true)
                .build();
    }

    /**
     * Declares the inventory queue. Receives cancelled order events to release stock.
     */
    @Bean
    public Queue inventoryQueue() {
        return QueueBuilder
                .durable(INVENTORY_QUEUE)
                .withArgument("x-dead-letter-exchange", ORDERS_EXCHANGE + ".dlx")
                .withArgument("x-dead-letter-routing-key", "dead.inventory")
                .build();
    }

    /**
     * Declares the notification queue. Receives created and shipped order events.
     */
    @Bean
    public Queue notificationQueue() {
        return QueueBuilder
                .durable(NOTIFICATION_QUEUE)
                .withArgument("x-dead-letter-exchange", ORDERS_EXCHANGE + ".dlx")
                .withArgument("x-dead-letter-routing-key", "dead.notification")
                .build();
    }

    /**
     * Binds the inventory queue to order.cancelled routing key.
     */
    @Bean
    public Binding inventoryQueueCancelledBinding(Queue inventoryQueue, TopicExchange ordersExchange) {
        return BindingBuilder
                .bind(inventoryQueue)
                .to(ordersExchange)
                .with(ORDER_CANCELLED_ROUTING_KEY);
    }

    /**
     * Binds the notification queue to order.created routing key.
     */
    @Bean
    public Binding notificationQueueCreatedBinding(Queue notificationQueue, TopicExchange ordersExchange) {
        return BindingBuilder
                .bind(notificationQueue)
                .to(ordersExchange)
                .with(ORDER_CREATED_ROUTING_KEY);
    }

    /**
     * Binds the notification queue to order.shipped routing key.
     */
    @Bean
    public Binding notificationQueueShippedBinding(Queue notificationQueue, TopicExchange ordersExchange) {
        return BindingBuilder
                .bind(notificationQueue)
                .to(ordersExchange)
                .with(ORDER_SHIPPED_ROUTING_KEY);
    }

    /**
     * Jackson-based JSON message converter for RabbitMQ messages.
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /**
     * Configures the RabbitTemplate with the JSON converter.
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate rabbitTemplate = new RabbitTemplate(connectionFactory);
        rabbitTemplate.setMessageConverter(jsonMessageConverter());
        rabbitTemplate.setConfirmCallback((correlationData, ack, cause) -> {
            if (!ack) {
                // Log publish failure; in production, consider persistent retry mechanism
                System.err.println("Message publish failed: " + cause);
            }
        });
        return rabbitTemplate;
    }
}
