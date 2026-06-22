package com.nhnacademy.library.core.review.listener;

import com.nhnacademy.library.core.review.event.ReviewAiSummaryEvent;
import com.nhnacademy.library.core.review.message.ReviewSummaryMessageProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 리뷰 통계 커밋 이후 AI 요약 작업을 RabbitMQ에 전달합니다.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(
        name = "app.rabbitmq.review-summary.enabled",
        havingValue = "true"
)
public class ReviewAiSummaryEventListener {

    private final ReviewSummaryMessageProducer messageProducer;

    @Async
    @TransactionalEventListener(
            phase = TransactionPhase.AFTER_COMMIT
    )
    public void handle(ReviewAiSummaryEvent event) {
        try {
            messageProducer.send(event.bookId());
        } catch (RuntimeException exception) {
            log.error(
                    "AI 리뷰 요약 메시지 발행 실패: bookId={}",
                    event.bookId(),
                    exception
            );
        }
    }
}
