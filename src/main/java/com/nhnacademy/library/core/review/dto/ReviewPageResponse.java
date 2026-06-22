package com.nhnacademy.library.core.review.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * 페이징된 도서 리뷰 목록 응답입니다.
 */
public record ReviewPageResponse(
        List<ReviewResponse> reviews,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {

    public static ReviewPageResponse from(Page<BookReviewProjection> page) {
        return new ReviewPageResponse(
                page.getContent().stream()
                        .map(BookReviewProjection::toResponse)
                        .toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }

    /**
     * 조회 트랜잭션 안에서 엔티티 값을 복사해 두는 내부 투영 값입니다.
     */
    public record BookReviewProjection(
            Long id,
            Long bookId,
            String reviewerId,
            long rating,
            String content,
            java.time.OffsetDateTime createdAt,
            java.time.OffsetDateTime updatedAt
    ) {

        public ReviewResponse toResponse() {
            return new ReviewResponse(
                    id,
                    bookId,
                    reviewerId,
                    rating,
                    content,
                    createdAt,
                    updatedAt
            );
        }
    }
}
