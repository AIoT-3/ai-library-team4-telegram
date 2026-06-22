package com.nhnacademy.library.core.review.dto;

import com.nhnacademy.library.core.review.domain.BookReview;

import java.time.OffsetDateTime;

/**
 * 사용자에게 노출하는 리뷰 한 건의 응답입니다.
 */
public record ReviewResponse(
        Long id,
        Long bookId,
        String reviewerId,
        long rating,
        String content,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {

    public static ReviewResponse from(BookReview review) {
        return new ReviewResponse(
                review.getId(),
                review.getBook().getId(),
                review.getReviewerId(),
                review.getRating(),
                review.getContent(),
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }
}
