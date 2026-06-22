package com.nhnacademy.library.core.review.service;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.book.repository.BookRepository;
import com.nhnacademy.library.core.review.domain.BookReviewSummary;
import com.nhnacademy.library.core.review.dto.ReviewCreateRequest;
import com.nhnacademy.library.core.review.dto.ReviewPageResponse;
import com.nhnacademy.library.core.review.dto.ReviewSummaryResponse;
import com.nhnacademy.library.core.review.event.ReviewAiSummaryEvent;
import com.nhnacademy.library.core.review.repository.BookReviewRepository;
import com.nhnacademy.library.core.review.repository.BookReviewSummaryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 리뷰 저장 이후 이벤트를 통해 리뷰 통계가 갱신되는 전체 흐름을 검증합니다.
 */
@SpringBootTest
@RecordApplicationEvents
class ReviewStatisticsIntegrationTest {

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private BookReviewRepository reviewRepository;

    @Autowired
    private BookReviewSummaryRepository summaryRepository;

    @Autowired
    private ReviewQueryService reviewQueryService;

    @Autowired
    private ApplicationEvents applicationEvents;

    @BeforeEach
    void clearData() {
        summaryRepository.deleteAll();
        reviewRepository.deleteAll();
        bookRepository.deleteAll();
    }

    @Test
    @DisplayName("리뷰가 저장되면 도서별 리뷰 통계를 계산해 요약 테이블에 저장한다")
    void createsAndUpdatesReviewStatisticsAfterReviewCommit() {
        Book book = bookRepository.save(new Book(
                1L,
                "9781234567890",
                null,
                "테스트 도서",
                "테스트 저자",
                "테스트 출판사",
                null,
                null,
                BigDecimal.valueOf(20_000),
                null,
                "테스트 도서 내용",
                null,
                null,
                null,
                null,
                "Y",
                "Y",
                null
        ));

        reviewService.createReview(new ReviewCreateRequest(
                book.getId(),
                "reviewer-1",
                5,
                "설명이 이해하기 쉽습니다."
        ));
        reviewService.createReview(new ReviewCreateRequest(
                book.getId(),
                "reviewer-2",
                3,
                "예제가 조금 더 많으면 좋겠습니다."
        ));

        BookReviewSummary summary = summaryRepository.findByBookId(book.getId())
                .orElseThrow();

        assertThat(summary.getReviewCount()).isEqualTo(2L);
        assertThat(summary.getAverageRating())
                .isEqualByComparingTo("4.00");
        assertThat(summary.getRating1Count()).isZero();
        assertThat(summary.getRating2Count()).isZero();
        assertThat(summary.getRating3Count()).isEqualTo(1L);
        assertThat(summary.getRating4Count()).isZero();
        assertThat(summary.getRating5Count()).isEqualTo(1L);
        assertThat(summary.getLastReviewedAt()).isNotNull();
        assertThat(summary.isSummaryDirty()).isTrue();
        assertThat(summary.isGenerating()).isFalse();

        ReviewPageResponse reviewPage = reviewQueryService.getReviews(
                book.getId(),
                PageRequest.of(0, 10)
        );
        ReviewSummaryResponse summaryResponse =
                reviewQueryService.getSummary(book.getId());

        assertThat(reviewPage.reviews()).hasSize(2);
        assertThat(reviewPage.totalElements()).isEqualTo(2L);
        assertThat(summaryResponse.reviewCount()).isEqualTo(2L);
        assertThat(summaryResponse.averageRating())
                .isEqualByComparingTo("4.00");
        assertThat(applicationEvents.stream(ReviewAiSummaryEvent.class))
                .hasSize(2);

        BookSearchResponse searchResult = bookRepository.search(
                        PageRequest.of(0, 10),
                        new BookSearchRequest("테스트 도서", null)
                )
                .getContent()
                .getFirst();

        assertThat(searchResult.getReviewCount()).isEqualTo(2L);
        assertThat(searchResult.getAverageRating())
                .isEqualByComparingTo("4.00");
    }
}
