package com.nhnacademy.library.front.web.dto;

/**
 * AI 추천 결과와 실제 도서 정보를 결합하여 화면에 전달하는 응답 DTO입니다.
 */
public record BookRagRecommendationView(
        long id,
        String title,
        String authorName,
        String publisherName,
        String imageUrl,
        int relevance,
        String why
) {
}
