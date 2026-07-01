package com.nhnacademy.library.core.assistant.dto;

/**
 * AI 도서관 비서가 반환하는 추천 도서별 답변입니다.
 */
public record AssistantBookAnswer(
        Long bookId,
        String answer
) {
}
