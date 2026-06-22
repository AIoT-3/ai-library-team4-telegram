package com.nhnacademy.library.core.review.service;

import com.nhnacademy.library.core.book.repository.BookRepository;
import com.nhnacademy.library.core.review.domain.BookReview;
import com.nhnacademy.library.core.review.dto.ReviewPageResponse;
import com.nhnacademy.library.core.review.dto.ReviewSummaryResponse;
import com.nhnacademy.library.core.review.repository.BookReviewRepository;
import com.nhnacademy.library.core.review.repository.BookReviewSummaryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 리뷰 목록과 도서별 리뷰 통계 및 AI 요약 조회를 담당합니다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewQueryService {

    private final BookRepository bookRepository;
    private final BookReviewRepository reviewRepository;
    private final BookReviewSummaryRepository summaryRepository;

    public ReviewPageResponse getReviews(Long bookId, Pageable pageable) {
        validateBookExists(bookId);

        Page<ReviewPageResponse.BookReviewProjection> reviews =
                reviewRepository.findAllByBookId(bookId, pageable)
                        .map(this::toProjection);

        return ReviewPageResponse.from(reviews);
    }

    public ReviewSummaryResponse getSummary(Long bookId) {
        validateBookExists(bookId);

        return summaryRepository.findByBookId(bookId)
                .map(ReviewSummaryResponse::from)
                .orElseGet(() -> ReviewSummaryResponse.empty(bookId));
    }

    private ReviewPageResponse.BookReviewProjection toProjection(
            BookReview review
    ) {
        return new ReviewPageResponse.BookReviewProjection(
                review.getId(),
                review.getBook().getId(),
                review.getReviewerId(),
                review.getRating(),
                review.getContent(),
                review.getCreatedAt(),
                review.getUpdatedAt()
        );
    }

    private void validateBookExists(Long bookId) {
        if (bookId == null || bookId <= 0) {
            throw new IllegalArgumentException(
                    "도서 ID는 양수여야 합니다."
            );
        }
        if (!bookRepository.existsById(bookId)) {
            throw new IllegalArgumentException(
                    "도서를 찾을 수 없습니다."
            );
        }
    }
}
