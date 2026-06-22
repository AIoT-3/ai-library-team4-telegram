package com.nhnacademy.library.core.review.listener;

import com.nhnacademy.library.core.review.message.ReviewSummaryMessage;
import com.nhnacademy.library.core.review.service.ReviewAiSummaryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * RabbitMQ에서 AI 리뷰 요약 작업을 받아 실제 요약 서비스를 실행합니다.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(
        name = "app.rabbitmq.review-summary.enabled",
        havingValue = "true"
)
public class ReviewSummaryMessageListener {

    private final ReviewAiSummaryService reviewAiSummaryService;

    @RabbitListener(
            queues = "${rabbitmq.queue.review-summary}"
    )
    public void receive(ReviewSummaryMessage message) {
        log.info(
                "AI 리뷰 요약 메시지 수신: bookId={}",
                message.bookId()
        );

        try {
            boolean generated = reviewAiSummaryService
                    .generateSummary(message.bookId());

            log.info(
                    "AI 리뷰 요약 메시지 처리 완료: bookId={}, generated={}",
                    message.bookId(),
                    generated
            );
        } catch (RuntimeException exception) {
            log.error(
                    "AI 리뷰 요약 메시지 처리 실패: bookId={}",
                    message.bookId(),
                    exception
            );
            throw exception;
        }
    }
}
