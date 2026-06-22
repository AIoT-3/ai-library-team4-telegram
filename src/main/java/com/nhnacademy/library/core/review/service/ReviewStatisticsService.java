package com.nhnacademy.library.core.review.service;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.repository.BookRepository;
import com.nhnacademy.library.core.review.domain.BookReviewSummary;
import com.nhnacademy.library.core.review.dto.ReviewStatisticsDto;
import com.nhnacademy.library.core.review.event.ReviewAiSummaryEvent;
import com.nhnacademy.library.core.review.repository.BookReviewRepository;
import com.nhnacademy.library.core.review.repository.BookReviewSummaryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 도서별 리뷰 통계를 계산하고 저장하는 서비스입니다.
 */
@Service
@RequiredArgsConstructor
public class ReviewStatisticsService {
    private final BookRepository bookRepository;
    private final BookReviewRepository reviewRepository;
    private final BookReviewSummaryRepository summaryRepository;
    private final ApplicationEventPublisher eventPublisher;
    /**
     * 리뷰 수, 평균 평점 및 별점별 개수를 다시 계산하여 저장합니다.
     *
     * 리뷰 생성 트랜잭션이 커밋된 후 실행되므로 새로운 트랜잭션을
     * 사용합니다.
     *
     * @param bookId 통계를 갱신할 도서 ID
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void updateStatistics(Long bookId) {
        ReviewStatisticsDto statistics = reviewRepository.calculateStatisticsByBookId(bookId);
        BookReviewSummary summary = summaryRepository.findByBookId(bookId)
                .orElseGet(()->{
                    Book book = bookRepository.findById(bookId)
                            .orElseThrow(()->
                                    new IllegalArgumentException(
                                            "도서를 찾을 수 없습니다."
                                    ));
                    return BookReviewSummary.create(book);
                });
        summary.updateStatistics(
                valueOrZero(statistics.reviewCount()),
                toBigDecimal(statistics.averageRating()),
                valueOrZero(statistics.rating1Count()),
                valueOrZero(statistics.rating2Count()),
                valueOrZero(statistics.rating3Count()),
                valueOrZero(statistics.rating4Count()),
                valueOrZero(statistics.rating5Count()),
                statistics.lastReviewedAt()
        );
        summaryRepository.save(summary);
        eventPublisher.publishEvent(new ReviewAiSummaryEvent(bookId));
    }
    // 값이 null이면 0L로 변환
    private long valueOrZero(Long value) {
        return value == null ? 0L : value;
    }
    // 값이 null이면 0.00로 변환
    private BigDecimal toBigDecimal(Double value) {
        if (value == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        // 소숫점 두번째 자리까지 반올림
        return BigDecimal.valueOf(value)
                .setScale(2, RoundingMode.HALF_UP);
    }
}
