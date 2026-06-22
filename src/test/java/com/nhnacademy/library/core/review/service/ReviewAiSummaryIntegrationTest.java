package com.nhnacademy.library.core.review.service;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.repository.BookRepository;
import com.nhnacademy.library.core.book.service.ai.BookAiService;
import com.nhnacademy.library.core.review.domain.BookReviewSummary;
import com.nhnacademy.library.core.review.dto.ReviewCreateRequest;
import com.nhnacademy.library.core.review.repository.BookReviewRepository;
import com.nhnacademy.library.core.review.repository.BookReviewSummaryRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.when;

/**
 * 리뷰 통계 이후 AI 누적 요약이 저장되는 전체 흐름을 검증합니다.
 */
@SpringBootTest
@TestPropertySource(properties = "app.review.min-count-for-summary=2")
class ReviewAiSummaryIntegrationTest {

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private ReviewAiSummaryService reviewAiSummaryService;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private BookReviewRepository reviewRepository;

    @Autowired
    private BookReviewSummaryRepository summaryRepository;

    @MockitoBean
    private BookAiService bookAiService;

    @BeforeEach
    void clearData() {
        summaryRepository.deleteAll();
        reviewRepository.deleteAll();
        bookRepository.deleteAll();
    }

    @Test
    @DisplayName("기존 요약과 마지막 요약 이후 리뷰를 병합해 누적 요약한다")
    void generatesIncrementalReviewSummary() {
        Book book = saveBook();

        createReview(book.getId(), "reviewer-1", 5, "설명이 쉽습니다.");
        createReview(book.getId(), "reviewer-2", 3, "예제가 부족합니다.");

        when(bookAiService.askAboutBooks(argThat(prompt ->
                prompt != null
                        && prompt.contains("설명이 쉽습니다.")
                        && prompt.contains("예제가 부족합니다.")
                        && prompt.contains("기존 요약:\n없음")
        ))).thenReturn("설명이 쉽지만 예제가 부족하며 입문자에게 적합합니다.");

        assertThat(reviewAiSummaryService.generateSummary(book.getId()))
                .isTrue();

        BookReviewSummary firstSummary =
                summaryRepository.findByBookId(book.getId()).orElseThrow();
        assertThat(firstSummary.getReviewSummary())
                .isEqualTo("설명이 쉽지만 예제가 부족하며 입문자에게 적합합니다.");
        assertThat(firstSummary.getLastSummarizedCount()).isEqualTo(2L);
        assertThat(firstSummary.isSummaryDirty()).isFalse();
        assertThat(firstSummary.isGenerating()).isFalse();

        createReview(book.getId(), "reviewer-3", 4, "실습 구성이 좋습니다.");

        when(bookAiService.askAboutBooks(argThat(prompt ->
                prompt != null
                        && prompt.contains(firstSummary.getReviewSummary())
                        && prompt.contains("실습 구성이 좋습니다.")
                        && !prompt.contains("평점 5/5: 설명이 쉽습니다.")
        ))).thenReturn("설명이 쉽고 실습 구성이 좋지만 예제 보강이 필요합니다.");

        assertThat(reviewAiSummaryService.generateSummary(book.getId()))
                .isTrue();

        BookReviewSummary updatedSummary =
                summaryRepository.findByBookId(book.getId()).orElseThrow();
        assertThat(updatedSummary.getReviewSummary())
                .isEqualTo("설명이 쉽고 실습 구성이 좋지만 예제 보강이 필요합니다.");
        assertThat(updatedSummary.getLastSummarizedCount()).isEqualTo(3L);
        assertThat(updatedSummary.isSummaryDirty()).isFalse();
    }

    private Book saveBook() {
        return bookRepository.save(new Book(
                1L,
                "9781234567891",
                null,
                "리뷰 요약 테스트 도서",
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
    }

    private void createReview(
            Long bookId,
            String reviewerId,
            int rating,
            String content
    ) {
        reviewService.createReview(new ReviewCreateRequest(
                bookId,
                reviewerId,
                rating,
                content
        ));
    }
}
