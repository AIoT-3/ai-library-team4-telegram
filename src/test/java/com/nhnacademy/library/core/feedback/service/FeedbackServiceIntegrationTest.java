package com.nhnacademy.library.core.feedback.service;

import com.nhnacademy.library.core.feedback.domain.FeedbackType;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackRequest;
import com.nhnacademy.library.core.feedback.repository.SearchFeedbackRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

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

    @Test
    void savesUpdatesAndAggregatesFeedback() {
        Long firstBookId = 1L;
        Long secondBookId = 2L;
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
                        firstBookId,
                        FeedbackType.GOOD
                )
        );
        feedbackService.recordFeedback(new FeedbackRequest(
                chatId,
                firstSessionId,
                secondBookId,
                FeedbackType.BAD
        ));
        feedbackService.recordFeedback(new FeedbackRequest(
                chatId,
                secondSessionId,
                firstBookId,
                FeedbackType.GOOD
        ));

        Long updatedFeedbackId = feedbackService.recordFeedback(
                new FeedbackRequest(
                        chatId,
                        firstSessionId,
                        firstBookId,
                        FeedbackType.BAD
                )
        );

        assertThat(updatedFeedbackId).isEqualTo(firstFeedbackId);
        assertThat(feedbackRepository.count()).isEqualTo(3);

        var firstBookStats =
                feedbackService.getBookFeedbackStats(firstBookId);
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
                .extracting(response -> response.bookId())
                .contains(firstBookId, secondBookId);

        var batchStats = feedbackService.getBookFeedbackStats(
                List.of(firstBookId, secondBookId)
        );
        assertThat(batchStats).containsOnlyKeys(
                firstBookId,
                secondBookId
        );
        assertThat(batchStats.get(secondBookId).badCount())
                .isEqualTo(1);
    }

    @Test
    void rejectsFeedbackForAnotherUsersSearchSession() {
        Long bookId = 3L;
        Long sessionId = feedbackService.createSearchSession(
                100L,
                "검색어"
        );

        assertThatThrownBy(() ->
                feedbackService.recordFeedback(new FeedbackRequest(
                        200L,
                        sessionId,
                        bookId,
                        FeedbackType.GOOD
                ))
        )
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("다른 사용자의 검색 세션에는 피드백을 남길 수 없습니다.");
    }

    private static org.assertj.core.data.Offset<Double> within(
            double value
    ) {
        return org.assertj.core.data.Offset.offset(value);
    }
}
