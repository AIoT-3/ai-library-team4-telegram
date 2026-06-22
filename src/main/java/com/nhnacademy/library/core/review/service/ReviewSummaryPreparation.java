package com.nhnacademy.library.core.review.service;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * AI 리뷰 요약 생성에 필요한 기존 요약과 신규 리뷰 정보를 전달합니다.
 */
public record ReviewSummaryPreparation(
        Long bookId,
        String bookTitle,
        String previousSummary,
        List<ReviewText> reviews,
        long summarizedReviewCount,
        OffsetDateTime summarizedThrough
) {

    /**
     * AI 프롬프트에 전달할 단일 리뷰
     */
    public record ReviewText(long rating, String content) {
    }
}
