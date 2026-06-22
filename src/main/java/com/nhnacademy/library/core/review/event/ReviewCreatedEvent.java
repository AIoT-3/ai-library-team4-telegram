package com.nhnacademy.library.core.review.event;

/**
 * 도서 리뷰가 저장되었음을 알리는 도메인 이벤트입니다.
 *
 * 리뷰 통계 갱신과 AI 요약 요청 같은 후속 작업이 리뷰 생성 로직에 직접
 * 결합되지 않도록 리뷰 ID와 도서 ID만 전달합니다.
 *
 * @param reviewId 생성된 리뷰 ID
 * @param bookId 리뷰 대상 도서 ID
 */
public record ReviewCreatedEvent(
        Long reviewId,
        Long bookId
) {

    public ReviewCreatedEvent {
        if (reviewId == null || reviewId <= 0) {
            throw new IllegalArgumentException(
                    "생성된 리뷰 ID는 양수여야 합니다."
            );
        }
        if (bookId == null || bookId <= 0) {
            throw new IllegalArgumentException(
                    "리뷰 대상 도서 ID는 양수여야 합니다."
            );
        }
    }
}
