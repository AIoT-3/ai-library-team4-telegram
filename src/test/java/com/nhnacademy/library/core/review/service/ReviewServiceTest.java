package com.nhnacademy.library.core.review.service;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.repository.BookRepository;
import com.nhnacademy.library.core.review.domain.BookReview;
import com.nhnacademy.library.core.review.dto.ReviewCreateRequest;
import com.nhnacademy.library.core.review.event.ReviewCreatedEvent;
import com.nhnacademy.library.core.review.repository.BookReviewRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.lang.reflect.Field;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ReviewServiceTest {

    @Test
    void publishesEventAfterReviewIsSaved() throws Exception {
        BookRepository bookRepository = mock(BookRepository.class);
        BookReviewRepository reviewRepository =
                mock(BookReviewRepository.class);
        ApplicationEventPublisher eventPublisher =
                mock(ApplicationEventPublisher.class);
        Book book = mock(Book.class);
        when(book.getId()).thenReturn(100L);
        when(bookRepository.findById(100L)).thenReturn(Optional.of(book));
        when(reviewRepository.existsByBookIdAndReviewerId(
                100L,
                "reviewer-1"
        )).thenReturn(false);
        when(reviewRepository.save(
                org.mockito.ArgumentMatchers.any(BookReview.class)
        )).thenAnswer(invocation -> {
            BookReview review = invocation.getArgument(0);
            setId(review, 200L);
            return review;
        });
        ReviewService service = new ReviewService(
                bookRepository,
                reviewRepository,
                eventPublisher
        );
        ReviewCreateRequest request = new ReviewCreateRequest(
                100L,
                "reviewer-1",
                5,
                "설명이 이해하기 쉽습니다."
        );

        Long reviewId = service.createReview(request);

        assertThat(reviewId).isEqualTo(200L);
        verify(eventPublisher).publishEvent((Object) argThat(event -> {
            ReviewCreatedEvent createdEvent =
                    (ReviewCreatedEvent) event;
            return createdEvent.reviewId().equals(200L)
                    && createdEvent.bookId().equals(100L);
        }));
    }

    private void setId(BookReview review, Long id) throws Exception {
        Field idField = BookReview.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(review, id);
    }
}
