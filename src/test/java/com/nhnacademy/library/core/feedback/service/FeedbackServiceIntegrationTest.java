package com.nhnacademy.library.core.feedback.service;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.repository.BookRepository;
import com.nhnacademy.library.core.feedback.domain.FeedbackType;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackRequest;
import com.nhnacademy.library.core.feedback.repository.SearchFeedbackRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class FeedbackServiceIntegrationTest {

    @Autowired
    private FeedbackService feedbackService;

    @Autowired
    private SearchFeedbackRepository feedbackRepository;

    @Autowired
    private BookRepository bookRepository;

    @Test
    void savesUpdatesAndAggregatesFeedback() {
        Book firstBook = bookRepository.save(book(
                "9780000000001",
                "첫 번째 책"
        ));
        Book secondBook = bookRepository.save(book(
                "9780000000002",
                "두 번째 책"
        ));
        Long chatId = 100L;
        Long firstSessionId = feedbackService.createSearchSession(
                chatId,
                "스프링 입문"
        );
        Long secondSessionId = feedbackService.createSearchSession(
                chatId,
                "스프링 입문"
        );

        Long firstFeedbackId = feedbackService.recordFeedback(
                new FeedbackRequest(
                        chatId,
                        firstSessionId,
                        firstBook.getId(),
                        FeedbackType.GOOD
                )
        );
        feedbackService.recordFeedback(new FeedbackRequest(
                chatId,
                firstSessionId,
                secondBook.getId(),
                FeedbackType.BAD
        ));
        feedbackService.recordFeedback(new FeedbackRequest(
                chatId,
                secondSessionId,
                firstBook.getId(),
                FeedbackType.GOOD
        ));

        Long updatedFeedbackId = feedbackService.recordFeedback(
                new FeedbackRequest(
                        chatId,
                        firstSessionId,
                        firstBook.getId(),
                        FeedbackType.BAD
                )
        );

        assertThat(updatedFeedbackId).isEqualTo(firstFeedbackId);
        assertThat(feedbackRepository.count()).isEqualTo(3);

        var firstBookStats =
                feedbackService.getBookFeedbackStats(firstBook.getId());
        assertThat(firstBookStats.goodCount()).isEqualTo(1);
        assertThat(firstBookStats.badCount()).isEqualTo(1);
        assertThat(firstBookStats.feedbackScore()).isZero();

        var queryStats =
                feedbackService.getQueryFeedbackStats("스프링 입문");
        assertThat(queryStats.goodCount()).isEqualTo(1);
        assertThat(queryStats.badCount()).isEqualTo(2);
        assertThat(queryStats.feedbackScore())
                .isCloseTo(-1.0 / 3.0, within(0.0001));

        var userFeedback = feedbackService.getUserFeedback(chatId);
        assertThat(userFeedback).hasSize(3);
        assertThat(userFeedback)
                .extracting(response -> response.bookTitle())
                .contains(firstBook.getTitle(), secondBook.getTitle());

        var batchStats = feedbackService.getBookFeedbackStats(
                List.of(firstBook.getId(), secondBook.getId())
        );
        assertThat(batchStats).containsOnlyKeys(
                firstBook.getId(),
                secondBook.getId()
        );
        assertThat(batchStats.get(secondBook.getId()).badCount())
                .isEqualTo(1);
    }

    @Test
    void rejectsFeedbackForAnotherUsersSearchSession() {
        Book book = bookRepository.save(book(
                "9780000000003",
                "소유자 검증 책"
        ));
        Long sessionId = feedbackService.createSearchSession(
                100L,
                "검색어"
        );

        assertThatThrownBy(() ->
                feedbackService.recordFeedback(new FeedbackRequest(
                        200L,
                        sessionId,
                        book.getId(),
                        FeedbackType.GOOD
                ))
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("다른 사용자의 검색 세션에는 피드백을 남길 수 없습니다.");
    }

    private Book book(String isbn, String title) {
        return new Book(
                null,
                isbn,
                null,
                title,
                "테스트 저자",
                "테스트 출판사",
                LocalDate.of(2026, 1, 1),
                null,
                BigDecimal.valueOf(10_000),
                null,
                "테스트 도서 내용",
                null,
                null,
                null,
                LocalDate.of(2026, 1, 1),
                "Y",
                "Y",
                isbn
        );
    }

    private static org.assertj.core.data.Offset<Double> within(
            double value
    ) {
        return org.assertj.core.data.Offset.offset(value);
    }
}
