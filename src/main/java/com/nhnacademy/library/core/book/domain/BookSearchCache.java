package com.nhnacademy.library.core.book.domain;

import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * 시맨틱 캐시에 저장할 검색 결과입니다.
 *
 * @param question        사용자가 입력한 질문
 * @param questionVector  질문의 임베딩 벡터
 * @param recommendations AI 도서 추천 결과
 * @param createdAt       캐시 생성 시각
 */
public record BookSearchCache(
        String question,
        float[] questionVector,
        List<BookAiRecommendationResponse> recommendations,
        Instant createdAt
) {

    public BookSearchCache {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("캐시 질문은 비어 있을 수 없습니다.");
        }

        Objects.requireNonNull(questionVector, "질문 벡터는 null일 수 없습니다.");
        Objects.requireNonNull(recommendations, "추천 결과는 null일 수 없습니다.");
        Objects.requireNonNull(createdAt, "캐시 생성 시각은 null일 수 없습니다.");

        questionVector = questionVector.clone();
        recommendations = List.copyOf(recommendations);
    }

    @Override
    public float[] questionVector() {
        return questionVector.clone();
    }
}
