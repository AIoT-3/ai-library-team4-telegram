package com.nhnacademy.library.core.book.util;

import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.exception.AiResponseParseException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonParserTest {

    @Test
    void parsesMarkdownCodeFenceAndSortsByRelevance() {
        String response = """
                추천 결과입니다.
                ```json
                [
                  {"id": 2, "relevance": 80, "why": "기초 설명이 좋습니다."},
                  {"id": 1, "relevance": 95, "why": "질문과 직접 관련됩니다."}
                ]
                ```
                """;

        List<BookAiRecommendationResponse> recommendations =
                JsonParser.parseRecommendations(response);

        assertThat(recommendations)
                .extracting(BookAiRecommendationResponse::id)
                .containsExactly(1L, 2L);
    }

    @Test
    void keepsHigherScoreWhenBookIdIsDuplicated() {
        String response = """
                [
                  {"id": 1, "relevance": 70, "why": "첫 번째 이유"},
                  {"id": 1, "relevance": 90, "why": "더 관련 있는 이유"}
                ]
                """;

        List<BookAiRecommendationResponse> recommendations =
                JsonParser.parseRecommendations(response);

        assertThat(recommendations).singleElement().satisfies(recommendation -> {
            assertThat(recommendation.relevance()).isEqualTo(90);
            assertThat(recommendation.why()).isEqualTo("더 관련 있는 이유");
        });
    }

    @Test
    void rejectsOutOfRangeRelevance() {
        String response = """
                [
                  {"id": 1, "relevance": 101, "why": "잘못된 점수"}
                ]
                """;

        assertThatThrownBy(() -> JsonParser.parseRecommendations(response))
                .isInstanceOf(AiResponseParseException.class)
                .hasMessageContaining("0에서 100 사이");
    }

    @Test
    void ragParsingDropsZeroAndUnknownBookIds() {
        String response = """
                [
                  {"id": 0, "relevance": 99, "why": "ID 누락"},
                  {"id": 999, "relevance": 95, "why": "입력에 없는 책"},
                  {"id": 2, "relevance": 90, "why": "허용된 책"}
                ]
                """;

        List<BookAiRecommendationResponse> recommendations =
                JsonParser.parseRecommendations(
                        response,
                        Set.of(1L, 2L)
                );

        assertThat(recommendations)
                .extracting(BookAiRecommendationResponse::id)
                .containsExactly(2L);
    }
}
