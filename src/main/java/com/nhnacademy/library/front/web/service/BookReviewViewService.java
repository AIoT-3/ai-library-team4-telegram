package com.nhnacademy.library.front.web.service;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.repository.BookRepository;
import com.nhnacademy.library.core.review.dto.ReviewPageResponse;
import com.nhnacademy.library.core.review.dto.ReviewSummaryResponse;
import com.nhnacademy.library.core.review.service.ReviewQueryService;
import com.nhnacademy.library.front.web.dto.BookReviewPageView;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 리뷰 화면에 필요한 도서, 리뷰 목록, 통계 및 AI 요약을 조립합니다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookReviewViewService {

    private final BookRepository bookRepository;
    private final ReviewQueryService reviewQueryService;

    public BookReviewPageView getPage(Long bookId, Pageable pageable) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "도서를 찾을 수 없습니다."
                        )
                );
        ReviewPageResponse reviewPage =
                reviewQueryService.getReviews(bookId, pageable);
        ReviewSummaryResponse summary =
                reviewQueryService.getSummary(bookId);

        return BookReviewPageView.of(book, reviewPage, summary);
    }
}
