package com.supplychain.notificationservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // -----------------------------------------------------------------------
    // Exchange constants
    // -----------------------------------------------------------------------
    public static final String ORDER_EXCHANGE = "order.exchange";

    // -----------------------------------------------------------------------
    // Queue constants
    // -----------------------------------------------------------------------
    public static final String INVENTORY_QUEUE     = "inventory.queue";
    public static final String NOTIFICATION_QUEUE  = "notification.queue";
    public static final String SHIPPING_QUEUE      = "shipping.queue";

    // -----------------------------------------------------------------------
    // Routing key constants
    // -----------------------------------------------------------------------
    public static final String ORDER_CREATED_ROUTING_KEY  = "order.created";
    public static final String ORDER_SHIPPED_ROUTING_KEY  = "order.shipped";

    // -----------------------------------------------------------------------
    // Dead-Letter Exchange / Queue constants
    // -----------------------------------------------------------------------
    public static final String DLX_EXCHANGE         = "order.dlx";
    public static final String NOTIFICATION_DLQ      = "notification.dlq";

    // -----------------------------------------------------------------------
    // Exchange declarations
    // -----------------------------------------------------------------------

    /**
     * Main topic exchange for all order events.
     */
    @Bean
    public TopicExchange orderExchange() {
        return ExchangeBuilder.topicExchange(ORDER_EXCHANGE)
                .durable(true)
                .build();
    }

    /**
     * Dead-letter exchange for failed messages.
     */
    @Bean
    public TopicExchange deadLetterExchange() {
        return ExchangeBuilder.topicExchange(DLX_EXCHANGE)
                .durable(true)
                .build();
    }

    // -----------------------------------------------------------------------
    // Queue declarations
    // -----------------------------------------------------------------------

    /**
     * Notification queue — receives both ORDER_CREATED and ORDER_SHIPPED events.
     * Failed messages are routed to the DLX.
     */
    @Bean
    public Queue notificationQueue() {
        return QueueBuilder.durable(NOTIFICATION_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "notification.dead")
                .build();
    }

    /**
     * Inventory queue (declared here to ensure the topology is consistent
     * across services that share the same RabbitMQ broker).
     */
    @Bean
    public Queue inventoryQueue() {
        return QueueBuilder.durable(INVENTORY_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "inventory.dead")
                .build();
    }

    /**
     * Shipping queue (declared here to ensure the topology is consistent).
     */
    @Bean
    public Queue shippingQueue() {
        return QueueBuilder.durable(SHIPPING_QUEUE)
                .withArgument("x-dead-letter-exchange", DLX_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "shipping.dead")
                .build();
    }

    /**
     * Dead-letter queue for unprocessable notification messages.
     */
    @Bean
    public Queue notificationDeadLetterQueue() {
        return QueueBuilder.durable(NOTIFICATION_DLQ).build();
    }

    // -----------------------------------------------------------------------
    // Binding declarations
    // -----------------------------------------------------------------------

    /**
     * Bind notification queue to ORDER_CREATED routing key.
     */
    @Bean
    public Binding notificationOrderCreatedBinding(Queue notificationQueue,
                                                    TopicExchange orderExchange) {
        return BindingBuilder.bind(notificationQueue)
                .to(orderExchange)
                .with(ORDER_CREATED_ROUTING_KEY);
    }

    /**
     * Bind notification queue to ORDER_SHIPPED routing key.
     */
    @Bean
    public Binding notificationOrderShippedBinding(Queue notificationQueue,
                                                    TopicExchange orderExchange) {
        return BindingBuilder.bind(notificationQueue)
                .to(orderExchange)
                .with(ORDER_SHIPPED_ROUTING_KEY);
    }

    /**
     * Bind inventory queue to ORDER_CREATED routing key.
     */
    @Bean
    public Binding inventoryOrderCreatedBinding(Queue inventoryQueue,
                                                 TopicExchange orderExchange) {
        return BindingBuilder.bind(inventoryQueue)
                .to(orderExchange)
                .with(ORDER_CREATED_ROUTING_KEY);
    }

    /**
     * Bind shipping queue to ORDER_SHIPPED routing key.
     */
    @Bean
    public Binding shippingOrderShippedBinding(Queue shippingQueue,
                                                TopicExchange orderExchange) {
        return BindingBuilder.bind(shippingQueue)
                .to(orderExchange)
                .with(ORDER_SHIPPED_ROUTING_KEY);
    }

    /**
     * Bind DLQ to the dead-letter exchange.
     */
    @Bean
    public Binding notificationDlqBinding(Queue notificationDeadLetterQueue,
                                           TopicExchange deadLetterExchange) {
        return BindingBuilder.bind(notificationDeadLetterQueue)
                .to(deadLetterExchange)
                .with("notification.dead");
    }

    // -----------------------------------------------------------------------
    // Message converter
    // -----------------------------------------------------------------------

    /**
     * Jackson-based JSON message converter for AMQP messages.
     */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    // -----------------------------------------------------------------------
    // RabbitTemplate
    // -----------------------------------------------------------------------

    /**
     * RabbitTemplate wired with the JSON message converter and publisher confirms.
     */
    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }

    // -----------------------------------------------------------------------
    // Listener Container Factory
    // -----------------------------------------------------------------------

    /**
     * SimpleRabbitListenerContainerFactory configured for manual acknowledgement mode.
     * This allows the listener to explicitly ack or nack messages after processing.
     */
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory) {

        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter());
        factory.setAcknowledgeMode(AcknowledgeMode.MANUAL);
        factory.setPrefetchCount(10);
        factory.setConcurrentConsumers(2);
        factory.setMaxConcurrentConsumers(5);
        factory.setDefaultRequeueRejected(false); // route to DLX on rejection
        return factory;
    }
}
