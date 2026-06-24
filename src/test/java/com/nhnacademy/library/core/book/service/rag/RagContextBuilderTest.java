package com.nhnacademy.library.core.book.service.rag;

import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackStats;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class RagContextBuilderTest {

    @Test
    void includesReviewStatisticsAndAiSummaryWhenAvailable() {
        BookSearchResponse book = new BookSearchResponse(
                1L,
                "9781234567890",
                "자바 입문",
                null,
                "홍길동",
                "테스트 출판사",
                BigDecimal.valueOf(30_000),
                null,
                null,
                "자바 기초를 설명하는 책",
                new BigDecimal("4.50"),
                12L,
                "설명이 쉽고 입문자에게 적합하다는 평가가 많습니다."
        );

        String context = RagContextBuilder.build(List.of(book));

        assertThat(context)
                .contains("- 리뷰 수: 12개")
                .contains("- 평균 평점: 4.50/5.00")
                .contains("- AI 리뷰 요약: 설명이 쉽고 입문자에게 적합하다는 평가가 많습니다.");
    }

    @Test
    void omitsReviewFieldsWhenReviewInformationIsUnavailable() {
        BookSearchResponse book = new BookSearchResponse(
                1L,
                "9781234567890",
                "자바 입문",
                null,
                "홍길동",
                "테스트 출판사",
                BigDecimal.ZERO,
                null,
                null,
                "자바 기초를 설명하는 책"
        );

        String context = RagContextBuilder.build(List.of(book));

        assertThat(context)
                .doesNotContain("리뷰 수:")
                .doesNotContain("평균 평점:")
                .doesNotContain("AI 리뷰 요약:");
    }

    @Test
    void includesFeedbackWhenMinimumCountIsMet() {
        BookSearchResponse book = book();

        String context = RagContextBuilder.build(
                List.of(book),
                Map.of(1L, FeedbackStats.from(4, 1))
        );

        assertThat(context)
                .contains("- 사용자 피드백: 좋았음 4건, 별로였음 1건, 긍정 비율 80.0%");
    }

    @Test
    void omitsFeedbackWhenMinimumCountIsNotMet() {
        BookSearchResponse book = book();

        String context = RagContextBuilder.build(
                List.of(book),
                Map.of(1L, FeedbackStats.from(3, 1))
        );

        assertThat(context).doesNotContain("사용자 피드백:");
    }

    private BookSearchResponse book() {
        return new BookSearchResponse(
                1L,
                "9781234567890",
                "자바 입문",
                null,
                "홍길동",
                "테스트 출판사",
                BigDecimal.ZERO,
                null,
                null,
                "자바 기초를 설명하는 책"
        );
    }
}
