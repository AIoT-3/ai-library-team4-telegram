package com.nhnacademy.library.core.book.service.rag;

import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.book.service.ai.BookAiService;
import com.nhnacademy.library.core.book.util.JsonParser;
import com.nhnacademy.library.core.book.util.TokenEstimator;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackStats;
import com.nhnacademy.library.core.feedback.service.FeedbackService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 검색된 도서 목록으로 프롬프트를 만들고 AI 추천 결과를 생성하는 컴포넌트입니다.
 *
 * 컨텍스트 생성, LLM 호출, 응답 파싱, 검색 결과에 포함된 도서만 허용하는 검증과
 * 최대 추천 개수 제한을 담당합니다.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RagRecommendationGenerator {

    private static final int MAX_RECOMMENDATIONS = 5;

    private final BookAiService bookAiService;
    private final FeedbackService feedbackService;

    /**
     * 개인화 Context 없이 검색 후보 도서만으로 LLM 추천을 생성한다.
     */
    public List<BookAiRecommendationResponse> generate(
            String question,
            List<BookSearchResponse> books
    ) {
        return generate(question, books, null);
    }

    /**
     * 검색 후보와 사용자 선호 Context를 프롬프트에 넣고 후보 ID 안의 추천만 허용한다.
     */
    public List<BookAiRecommendationResponse> generate(
            String question,
            List<BookSearchResponse> books,
            String preferenceContext
    ) {
        if (books.isEmpty()) {
            return List.of();
        }

        List<Long> bookIds = books.stream()
                .map(BookSearchResponse::getId)
                .toList();
        Map<Long, FeedbackStats> feedbackStats =
                feedbackService.getBookFeedbackStats(bookIds);
        String context = RagContextBuilder.build(books, feedbackStats);

        log.info(
                "[RAG Context] books={}, characters={}, estimatedTokens={}",
                books.size(),
                context.length(),
                TokenEstimator.estimate(context)
        );

        String prompt = PromptTemplate.createJsonPrompt(
                question,
                context,
                preferenceContext
        );
        String rawResponse = bookAiService.askAboutBooks(prompt);

        Set<Long> retrievedBookIds = books.stream()
                .map(BookSearchResponse::getId)
                .collect(Collectors.toSet());

        List<BookAiRecommendationResponse> recommendations =
                JsonParser.parseRecommendations(
                        rawResponse,
                        retrievedBookIds
                );

        if (recommendations.isEmpty()) {
            log.warn(
                    "[RAG 응답 검증] AI 추천이 없어 검색 상위 도서를 fallback으로 사용합니다. allowedIds={}",
                    retrievedBookIds
            );
            return createFallbackRecommendations(books);
        }

        return recommendations.stream()
                .limit(MAX_RECOMMENDATIONS)
                .toList();
    }

    /**
     * LLM 추천이 비었을 때 DB 검색 상위 후보를 안전한 fallback 추천으로 변환한다.
     */
    private List<BookAiRecommendationResponse> createFallbackRecommendations(
            List<BookSearchResponse> books
    ) {
        return books.stream()
                .limit(MAX_RECOMMENDATIONS)
                .map(book -> new BookAiRecommendationResponse(
                        book.getId(),
                        50,
                        "AI가 추천 항목을 생성하지 않아 검색 관련도가 높은 도서를 안내합니다."
                ))
                .toList();
    }
}
