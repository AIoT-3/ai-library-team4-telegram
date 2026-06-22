package com.nhnacademy.library.core.review.message;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

/**
 * AI 리뷰 요약 작업 메시지를 RabbitMQ Exchange에 발행합니다.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(
        name = "app.rabbitmq.review-summary.enabled",
        havingValue = "true"
)
public class ReviewSummaryMessageProducer {

    private final RabbitTemplate rabbitTemplate;

    @Value("${rabbitmq.exchange.review-summary}")
    private String exchange;

    @Value("${rabbitmq.routing-key.review-summary}")
    private String routingKey;

    public void send(Long bookId) {
        ReviewSummaryMessage message =
                new ReviewSummaryMessage(bookId);

        rabbitTemplate.convertAndSend(
                exchange,
                routingKey,
                message
        );

        log.info(
                "AI 리뷰 요약 메시지 발행: bookId={}, exchange={}, routingKey={}",
                bookId,
                exchange,
                routingKey
        );
    }
}
