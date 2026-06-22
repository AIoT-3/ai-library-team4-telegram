package com.nhnacademy.library.core.review.event;

/**
 * 리뷰 통계 갱신 후 AI 리뷰 요약 작업을 요청하는 이벤트입니다.
 *
 * @param bookId 요약 대상 도서 ID
 */
public record ReviewAiSummaryEvent(Long bookId) {
    public ReviewAiSummaryEvent {
        if (bookId == null || bookId <= 0) {
            throw new IllegalArgumentException(
                    "AI 리뷰 요약 대상 도서 ID는 양수여야 합니다."
            );
        }
    }
}
