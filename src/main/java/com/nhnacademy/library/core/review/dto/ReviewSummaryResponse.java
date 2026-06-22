package com.nhnacademy.library.core.review.dto;

import com.nhnacademy.library.core.review.domain.BookReviewSummary;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * 도서별 리뷰 통계와 AI 요약 응답입니다.
 */
public record ReviewSummaryResponse(
        Long bookId,
        long reviewCount,
        BigDecimal averageRating,
        long rating1Count,
        long rating2Count,
        long rating3Count,
        long rating4Count,
        long rating5Count,
        String reviewSummary,
        boolean summaryDirty,
        boolean generating,
        OffsetDateTime lastReviewedAt,
        OffsetDateTime lastSummarizedAt
) {

    public static ReviewSummaryResponse from(BookReviewSummary summary) {
        return new ReviewSummaryResponse(
                summary.getBook().getId(),
                summary.getReviewCount(),
                summary.getAverageRating(),
                summary.getRating1Count(),
                summary.getRating2Count(),
                summary.getRating3Count(),
                summary.getRating4Count(),
                summary.getRating5Count(),
                summary.getReviewSummary(),
                summary.isSummaryDirty(),
                summary.isGenerating(),
                summary.getLastReviewedAt(),
                summary.getLastSummarizedAt()
        );
    }

    public static ReviewSummaryResponse empty(Long bookId) {
        return new ReviewSummaryResponse(
                bookId,
                0L,
                BigDecimal.ZERO.setScale(2),
                0L,
                0L,
                0L,
                0L,
                0L,
                null,
                false,
                false,
                null,
                null
        );
    }
}
