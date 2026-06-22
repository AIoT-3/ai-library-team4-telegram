package com.nhnacademy.library.core.review.domain;

import com.nhnacademy.library.core.book.domain.Book;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class BookReviewTest {

    private final Book book = mock(Book.class);

    @Test
    void createsReviewWithNormalizedValues() {
        BookReview review = BookReview.create(
                book,
                " reviewer-1 ",
                5,
                " 설명이 이해하기 쉽습니다. "
        );

        assertThat(review.getBook()).isSameAs(book);
        assertThat(review.getReviewerId()).isEqualTo("reviewer-1");
        assertThat(review.getRating()).isEqualTo(5);
        assertThat(review.getContent())
                .isEqualTo("설명이 이해하기 쉽습니다.");
    }

    @Test
    void rejectsRatingOutsideOneToFive() {
        assertThatThrownBy(() ->
                BookReview.create(book, "reviewer-1", 6, "리뷰")
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("1점에서 5점");
    }

    @Test
    void updatesRatingAndContent() {
        BookReview review =
                BookReview.create(book, "reviewer-1", 3, "기존 리뷰");

        review.update(4, " 수정된 리뷰 ");

        assertThat(review.getRating()).isEqualTo(4);
        assertThat(review.getContent()).isEqualTo("수정된 리뷰");
    }
}
