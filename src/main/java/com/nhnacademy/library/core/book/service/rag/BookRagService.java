package com.nhnacademy.library.core.book.service.rag;

import com.nhnacademy.library.core.book.domain.SearchType;
import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.book.dto.BookSearchResult;
import com.nhnacademy.library.core.book.service.cache.SemanticCacheService;
import com.nhnacademy.library.core.book.service.embedding.EmbeddingService;
import com.nhnacademy.library.core.book.service.search.BookSearchService;
import com.nhnacademy.library.core.config.CacheConfig;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 도서 검색부터 LLM 추천 생성과 캐시 저장까지 RAG 전체 흐름을 조율하는 서비스입니다.
 *
 * 질문 임베딩 생성, 시맨틱 캐시 조회, RAG 검색 전략 실행, 프롬프트 구성,
 * AI 호출 및 최종 추천 결과 저장을 순서대로 수행합니다.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BookRagService {

    private final BookSearchService bookSearchService;
    private final EmbeddingService embeddingService;
    private final SemanticCacheService semanticCacheService;
    private final RagRecommendationGenerator recommendationGenerator;

    @Cacheable(
            cacheNames = CacheConfig.BOOK_RECOMMENDATIONS_CACHE,
            key = "#question",
            unless = "#result == null || #result.isEmpty()"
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

        List<BookAiRecommendationResponse> result =
                recommendationGenerator.generate(
                        normalizedQuestion,
                        books
                );

        if (!result.isEmpty()) {
            semanticCacheService.save(
                    normalizedQuestion,
                    questionVector,
                    result
            );
        }

        return result;
    }

}
