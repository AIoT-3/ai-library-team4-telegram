package com.nhnacademy.library.core.review.Listener;

import com.nhnacademy.library.core.review.dto.ReviewStatisticsDto;
import com.nhnacademy.library.core.review.event.ReviewCreatedEvent;
import com.nhnacademy.library.core.review.service.ReviewStatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 리뷰 저장 트랜잭션이 완료된 후 도서의 리뷰 통계를 갱신하는 리스너입니다.
 *
 * 실제 통계 계산과 저장은 {@link ReviewStatisticsService}에 위임합니다.
 */
@Component
@RequiredArgsConstructor
public class ReviewCreatedEventListener {
    private final ReviewStatisticsService reviewStatisticsService;
    /**
     * 리뷰 생성 이벤트를 받아 해당 도서의 리뷰 통계를 갱신합니다.
     *
     * @param event 리뷰 생성 이벤트
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void handleReviewCreated(ReviewCreatedEvent event){
        reviewStatisticsService.updateStatistics(event.bookId());
    }
}
