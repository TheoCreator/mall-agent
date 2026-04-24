package com.mall.agent.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(prefix = "spring.rabbitmq", name = "enabled", havingValue = "true")
public class RabbitMqConfig {

    public static final String PRODUCT_SYNC_QUEUE = "mall.agent.product.sync.queue";
    public static final String MALL_EXCHANGE = "mall.direct.exchange";
    public static final String PRODUCT_SYNC_ROUTING_KEY = "product.sync";

    @Bean
    public Queue productSyncQueue() {
        return new Queue(PRODUCT_SYNC_QUEUE, true);
    }

    @Bean
    public DirectExchange mallExchange() {
        return new DirectExchange(MALL_EXCHANGE);
    }

    @Bean
    public Binding productSyncBinding(Queue productSyncQueue, DirectExchange mallExchange) {
        return BindingBuilder.bind(productSyncQueue).to(mallExchange).with(PRODUCT_SYNC_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
