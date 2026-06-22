package com.nhnacademy.library.core.review.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * AI 리뷰 요약용 Exchange, Queue, DLX 및 DLQ를 선언합니다.
 */
@Configuration
@EnableRabbit
@ConditionalOnProperty(
        name = "app.rabbitmq.review-summary.enabled",
        havingValue = "true"
)
public class ReviewSummaryRabbitConfig {

    @Bean
    public DirectExchange reviewSummaryExchange(
            @Value("${rabbitmq.exchange.review-summary}")
            String exchangeName
    ) {
        return new DirectExchange(exchangeName, true, false);
    }

    @Bean
    public DirectExchange reviewSummaryDeadLetterExchange(
            @Value("${rabbitmq.dlx.review-summary}")
            String deadLetterExchangeName
    ) {
        return new DirectExchange(
                deadLetterExchangeName,
                true,
                false
        );
    }

    @Bean
    public Queue reviewSummaryQueue(
            @Value("${rabbitmq.queue.review-summary}")
            String queueName,
            @Value("${rabbitmq.dlx.review-summary}")
            String deadLetterExchangeName,
            @Value("${rabbitmq.dlq-routing-key.review-summary}")
            String deadLetterRoutingKey
    ) {
        return QueueBuilder.durable(queueName)
                .deadLetterExchange(deadLetterExchangeName)
                .deadLetterRoutingKey(deadLetterRoutingKey)
                .build();
    }

    @Bean
    public Queue reviewSummaryDeadLetterQueue(
            @Value("${rabbitmq.dlq.review-summary}")
            String deadLetterQueueName
    ) {
        return QueueBuilder.durable(deadLetterQueueName).build();
    }

    @Bean
    public Binding reviewSummaryBinding(
            Queue reviewSummaryQueue,
            DirectExchange reviewSummaryExchange,
            @Value("${rabbitmq.routing-key.review-summary}")
            String routingKey
    ) {
        return BindingBuilder.bind(reviewSummaryQueue)
                .to(reviewSummaryExchange)
                .with(routingKey);
    }

    @Bean
    public Binding reviewSummaryDeadLetterBinding(
            Queue reviewSummaryDeadLetterQueue,
            DirectExchange reviewSummaryDeadLetterExchange,
            @Value("${rabbitmq.dlq-routing-key.review-summary}")
            String deadLetterRoutingKey
    ) {
        return BindingBuilder.bind(reviewSummaryDeadLetterQueue)
                .to(reviewSummaryDeadLetterExchange)
                .with(deadLetterRoutingKey);
    }

    @Bean
    public MessageConverter reviewSummaryMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
