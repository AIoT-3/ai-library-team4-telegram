package com.nhnacademy.library.core.book.dto;

/**
 * AI 추천 결과와 실제 도서 정보를 결합한 공용 DTO입니다.
 */
public record BookRecommendationDetails(
        long id,
        String title,
        String authorName,
        String publisherName,
        String imageUrl,
        int relevance,
        String why
) {
}
