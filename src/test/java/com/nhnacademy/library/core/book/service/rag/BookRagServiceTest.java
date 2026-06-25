package com.nhnacademy.library.core.book.service.rag;

import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.book.service.search.strategy.RagSearchStrategy;
import com.nhnacademy.library.core.feedback.service.FeedbackService;
import com.nhnacademy.library.core.personalization.UserPreferenceContextBuilder;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookRagServiceTest {

    private final RagSearchStrategy ragSearchStrategy = mock(RagSearchStrategy.class);
    private final RagRecommendationGenerator recommendationGenerator =
            mock(RagRecommendationGenerator.class);
    private final FeedbackService feedbackService = mock(FeedbackService.class);
    private final UserPreferenceContextBuilder userPreferenceContextBuilder =
            new UserPreferenceContextBuilder();

    private final BookRagService bookRagService = new BookRagService(
            ragSearchStrategy,
            recommendationGenerator,
            feedbackService,
            userPreferenceContextBuilder
    );

    @Test
    void returnsEmptyResultWhenNoBooksFound() {
        when(ragSearchStrategy.search(any(), any()))
                .thenReturn(Page.empty());

        List<BookAiRecommendationResponse> result =
                bookRagService.recommendBooks("자바 책 추천");

        assertThat(result).isEmpty();
        verify(recommendationGenerator, never())
                .generate(any(), any(), any());
    }

    @Test
    void generatesRecommendationsFromRagSearchResult() {
        BookSearchResponse book = new BookSearchResponse(
                1L,
                "9791165930377",
                "Java의 정석",
                null,
                "남궁성",
                "도우출판",
                null,
                null,
                null,
                "자바 기초",
                0.1
        );
        List<BookAiRecommendationResponse> recommendations = List.of(
                new BookAiRecommendationResponse(1L, 90, "자바 입문에 적합합니다.")
        );

        when(ragSearchStrategy.search(any(), any()))
                .thenReturn(new PageImpl<>(List.of(book)));
        when(recommendationGenerator.generate(any(), any(), any()))
                .thenReturn(recommendations);

        List<BookAiRecommendationResponse> result =
                bookRagService.recommendBooks(100L, "자바 책 추천");

        assertThat(result).isEqualTo(recommendations);
        verify(feedbackService).getUserFeedbackProfile(100L);
    }
}
