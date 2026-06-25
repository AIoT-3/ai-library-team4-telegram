package com.nhnacademy.library.core.book.service.rag;

import com.nhnacademy.library.core.book.domain.SearchType;
import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.book.service.search.strategy.RagSearchStrategy;
import com.nhnacademy.library.core.feedback.dto.feedback.UserFeedbackProfile;
import com.nhnacademy.library.core.feedback.service.FeedbackService;
import com.nhnacademy.library.core.personalization.UserPreferenceContextBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookRagService {

    private final RagSearchStrategy ragSearchStrategy;
    private final RagRecommendationGenerator recommendationGenerator;
    private final FeedbackService feedbackService;
    private final UserPreferenceContextBuilder userPreferenceContextBuilder;

    /**
     * 사용자 정보 없이 일반 RAG 도서 추천을 수행한다.
     */
    public List<BookAiRecommendationResponse> recommendBooks(String question) {
        return recommendBooks(null, question);
    }

    /**
     * 사용자 피드백 Context를 보조 정보로 포함해 RAG 도서 추천을 수행한다.
     */
    public List<BookAiRecommendationResponse> recommendBooks(Long userId, String question) {
        String normalizedQuestion = normalizeQuestion(question);

        log.info("RAG 도서 추천 요청: userId={}, question={}", userId, normalizedQuestion);

        BookSearchRequest request = new BookSearchRequest(
                normalizedQuestion,
                null,
                SearchType.RAG,
                null
        );
        Page<BookSearchResponse> searchResult =
                ragSearchStrategy.search(PageRequest.of(0, 5), request);

        List<BookSearchResponse> books = searchResult.getContent();

        log.info("검색된 도서 수: {}", books.size());

        if (books.isEmpty()) {
            log.info("검색된 도서가 없어 추천 생성을 중단합니다.");
            return List.of();
        }

        String preferenceContext = buildPreferenceContext(userId);

        List<BookAiRecommendationResponse> result =
                recommendationGenerator.generate(
                        normalizedQuestion,
                        books,
                        preferenceContext
                );
        log.info("AI 추천 결과 수: {}", result.size());
        return result;
    }

    /**
     * RAG 검색에 사용할 질문을 검증하고 앞뒤 공백을 제거한다.
     */
    private String normalizeQuestion(String question) {
        if (question == null || question.isBlank()) {
            throw new IllegalArgumentException("검색어는 비어 있을 수 없습니다.");
        }
        return question.trim();
    }

    /**
     * 사용자의 GOOD/BAD 피드백 이력을 LLM 프롬프트용 선호 Context로 변환한다.
     */
    private String buildPreferenceContext(Long userId) {
        if (userId == null) {
            return userPreferenceContextBuilder.build(null);
        }
        UserFeedbackProfile profile = feedbackService.getUserFeedbackProfile(userId);
        return userPreferenceContextBuilder.build(profile);
    }
}
