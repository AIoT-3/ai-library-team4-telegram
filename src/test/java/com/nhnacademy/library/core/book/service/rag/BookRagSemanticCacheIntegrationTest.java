package com.nhnacademy.library.core.book.service.rag;

import com.nhnacademy.library.core.book.dto.BookSearchResult;
import com.nhnacademy.library.core.book.service.ai.BookAiService;
import com.nhnacademy.library.core.book.service.cache.SemanticCacheService;
import com.nhnacademy.library.core.book.service.embedding.EmbeddingService;
import com.nhnacademy.library.core.book.service.search.BookSearchService;
import com.nhnacademy.library.core.config.CacheConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig({
        CacheConfig.class,
        BookRagSemanticCacheIntegrationTest.TestConfig.class
})
class BookRagSemanticCacheIntegrationTest {

    @Autowired
    private BookRagService bookRagService;

    @Autowired
    private BookSearchService bookSearchService;

    @Autowired
    private EmbeddingService embeddingService;

    @Autowired
    private SemanticCacheService semanticCacheService;

    @Test
    void similarQuestionsUseSemanticCache() {
        when(embeddingService.getEmbedding("자바 책 추천"))
                .thenReturn(new float[]{1.0f, 2.0f});
        when(embeddingService.getEmbedding("자바 도서 알려줘"))
                .thenReturn(new float[]{2.0f, 4.0f});
        when(semanticCacheService.findCachedResult(any(), any()))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(List.of()));
        when(bookSearchService.searchBooks(any(Pageable.class), any()))
                .thenReturn(new BookSearchResult(Page.empty()));

        bookRagService.recommendBooks("자바 책 추천");
        bookRagService.recommendBooks("자바 도서 알려줘");

        verify(bookSearchService, times(1))
                .searchBooks(any(Pageable.class), any());
    }

    @Configuration
    static class TestConfig {

        @Bean
        BookSearchService bookSearchService() {
            return mock(BookSearchService.class);
        }

        @Bean
        BookAiService bookAiService() {
            return mock(BookAiService.class);
        }

        @Bean
        EmbeddingService embeddingService() {
            return mock(EmbeddingService.class);
        }

        @Bean
        SemanticCacheService semanticCacheService() {
            return mock(SemanticCacheService.class);
        }

        @Bean
        RagRecommendationGenerator ragRecommendationGenerator() {
            RagRecommendationGenerator generator =
                    mock(RagRecommendationGenerator.class);
            when(generator.generate(any(), any()))
                    .thenReturn(List.of());
            return generator;
        }

        @Bean
        BookRagService bookRagService(
                BookSearchService bookSearchService,
                EmbeddingService embeddingService,
                SemanticCacheService semanticCacheService,
                RagRecommendationGenerator recommendationGenerator
        ) {
            return new BookRagService(
                    bookSearchService,
                    embeddingService,
                    semanticCacheService,
                    recommendationGenerator
            );
        }
    }
}
