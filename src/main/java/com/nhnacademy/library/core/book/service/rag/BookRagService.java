package com.nhnacademy.library.core.book.service.rag;

import com.nhnacademy.library.core.book.domain.SearchType;
import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.book.dto.BookSearchResult;
import com.nhnacademy.library.core.book.service.ai.BookAiService;
import com.nhnacademy.library.core.book.service.cache.SemanticCacheService;
import com.nhnacademy.library.core.book.service.embedding.EmbeddingService;
import com.nhnacademy.library.core.book.service.search.BookSearchService;
import com.nhnacademy.library.core.book.util.JsonParser;
import com.nhnacademy.library.core.book.util.TokenEstimator;
import com.nhnacademy.library.core.config.CacheConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookRagService {

    private static final int MAX_RECOMMENDATIONS = 5; // 최대 추천 5개
    private final BookSearchService bookSearchService;
    private final BookAiService bookAiService;
    private final EmbeddingService embeddingService;
    private final SemanticCacheService semanticCacheService;

    @Cacheable(
            cacheNames = CacheConfig.BOOK_RECOMMENDATIONS_CACHE,
            key = "#question"
    )
    public List<BookAiRecommendationResponse> recommendBooks(String question) {
        if (!StringUtils.hasText(question)) {
            throw new IllegalArgumentException("질문은 비어 있을 수 없습니다.");
        }

        String normalizedQuestion = question.trim();
        float[] questionVector = embeddingService.getEmbedding(normalizedQuestion);

        var cachedResult = semanticCacheService.findCachedResult(
                normalizedQuestion,
                questionVector
        );
        if (cachedResult.isPresent()) {
            return cachedResult.get();
        }

        BookSearchRequest request = new BookSearchRequest(
                normalizedQuestion,
                null,
                SearchType.RAG,
                questionVector,
                false
        );

        BookSearchResult searchResult = bookSearchService.searchBooks(
                Pageable.unpaged(),
                request
        );
        List<BookSearchResponse> books = searchResult.books().getContent();

        log.info("검색된 도서 수 : {}", books.size());

        if (books.isEmpty()) {
            List<BookAiRecommendationResponse> emptyResult = List.of();
            semanticCacheService.save(
                    normalizedQuestion,
                    questionVector,
                    emptyResult
            );
            return emptyResult;
        }

        String context = RagContextBuilder.build(books);
        log.info(
                "[RAG Context] books={}, characters={}, estimatedTokens={}",
                books.size(),
                context.length(),
                TokenEstimator.estimate(context)
        );
        String prompt = PromptTemplate.createJsonPrompt(normalizedQuestion, context);
        String rawResponse = bookAiService.askAboutBooks(prompt);

        List<BookAiRecommendationResponse> recommendations =
                JsonParser.parseRecommendations(rawResponse);

        Set<Long> retrievedBookIds = books.stream()
                .map(BookSearchResponse::getId)
                .collect(Collectors.toSet());

        List<BookAiRecommendationResponse> result = recommendations.stream()
                .filter(recommendation ->
                        retrievedBookIds.contains(recommendation.id()))
                .limit(MAX_RECOMMENDATIONS)
                .toList();

        semanticCacheService.save(
                normalizedQuestion,
                questionVector,
                result
        );

        return result;
    }

}
