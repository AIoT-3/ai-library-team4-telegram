package com.nhnacademy.library.core.review.service;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.repository.BookRepository;
import com.nhnacademy.library.core.review.domain.BookReview;
import com.nhnacademy.library.core.review.dto.ReviewCreateRequest;
import com.nhnacademy.library.core.review.event.ReviewCreatedEvent;
import com.nhnacademy.library.core.review.repository.BookReviewRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReviewService {

    private final BookRepository bookRepository;
    private final BookReviewRepository reviewRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public Long createReview(ReviewCreateRequest request) {
        if (reviewRepository.existsByBookIdAndReviewerId(
                request.bookId(),
                request.reviewerId()
        )) {
            throw new IllegalArgumentException(
                    "이미 해당 도서에 리뷰를 작성했습니다."
            );
        }

        Book book = bookRepository.findById(request.bookId())
                .orElseThrow(() ->
                        new IllegalArgumentException("도서를 찾을 수 없습니다.")
                );

        BookReview review = BookReview.create(
                book,
                request.reviewerId(),
                request.rating(),
                request.content()
        );

        BookReview savedReview = reviewRepository.save(review);

        eventPublisher.publishEvent(new ReviewCreatedEvent(
                savedReview.getId(),
                book.getId()
        ));

        return savedReview.getId();
    }
}
