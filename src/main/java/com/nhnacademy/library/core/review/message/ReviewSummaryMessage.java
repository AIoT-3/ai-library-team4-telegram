package com.nhnacademy.library.core.review.message;

/**
 * RabbitMQ를 통해 전달하는 AI 리뷰 요약 작업 메시지입니다.
 *
 * @param bookId 요약 대상 도서 ID
 */
public record ReviewSummaryMessage(Long bookId) {

    public ReviewSummaryMessage {
        if (bookId == null || bookId <= 0) {
            throw new IllegalArgumentException(
                    "AI 리뷰 요약 대상 도서 ID는 양수여야 합니다."
            );
        }
    }
}
