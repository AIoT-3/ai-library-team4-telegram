package com.nhnacademy.library.front.web.dto;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.review.dto.ReviewPageResponse;
import com.nhnacademy.library.core.review.dto.ReviewSummaryResponse;

/**
 * 리뷰 화면에 필요한 도서 정보, 리뷰 목록, 리뷰 요약을 묶은 모델입니다.
 */
public record BookReviewPageView(
        Long bookId,
        String isbn,
        String title,
        String authorName,
        String publisherName,
        String imageUrl,
        ReviewPageResponse reviewPage,
        ReviewSummaryResponse summary
) {

    public static BookReviewPageView of(
            Book book,
            ReviewPageResponse reviewPage,
            ReviewSummaryResponse summary
    ) {
        return new BookReviewPageView(
                book.getId(),
                book.getIsbn(),
                book.getTitle(),
                book.getAuthorName(),
                book.getPublisherName(),
                book.getImageUrl(),
                reviewPage,
                summary
        );
    }
}
