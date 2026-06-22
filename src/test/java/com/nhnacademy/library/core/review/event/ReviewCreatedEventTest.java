package com.nhnacademy.library.core.review.event;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReviewCreatedEventTest {

    @Test
    void createsEventWithReviewAndBookIds() {
        ReviewCreatedEvent event = new ReviewCreatedEvent(10L, 20L);

        assertThat(event.reviewId()).isEqualTo(10L);
        assertThat(event.bookId()).isEqualTo(20L);
    }

    @Test
    void rejectsInvalidIds() {
        assertThatThrownBy(() -> new ReviewCreatedEvent(0L, 20L))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ReviewCreatedEvent(10L, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
