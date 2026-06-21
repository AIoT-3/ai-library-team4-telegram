package com.nhnacademy.library.core.book.service.cache;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nhnacademy.library.core.book.domain.BookSearchCache;
import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.repository.BookSearchCacheRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SemanticCacheServiceTest {

    private static final OffsetDateTime NOW =
            OffsetDateTime.parse("2026-06-21T00:00:00Z");

    private BookSearchCacheRepository cacheRepository;
    private RecommendationCacheCodec cacheCodec;
    private SemanticCacheService semanticCacheService;

    @BeforeEach
    void setUp() {
        cacheRepository = mock(BookSearchCacheRepository.class);
        cacheCodec = new RecommendationCacheCodec(new ObjectMapper());
        semanticCacheService = new SemanticCacheService(
                cacheRepository,
                cacheCodec,
                Clock.fixed(NOW.toInstant(), ZoneOffset.UTC)
        );
    }

    @Test
    void databaseMatchReturnsCachedRecommendationsAndRecordsAccess() {
        List<BookAiRecommendationResponse> recommendations = recommendations();
        BookSearchCache cache = BookSearchCache.create(
                "자바 책 추천",
                new float[]{1.0f, 2.0f},
                cacheCodec.encode(recommendations),
                NOW.minusMinutes(10),
                1800
        );
        float[] queryVector = {2.0f, 4.0f};
        when(cacheRepository.findBestMatch(queryVector, 0.98))
                .thenReturn(Optional.of(cache));

        var result = semanticCacheService.findCachedResult(
                "자바 도서 추천",
                queryVector
        );

        assertThat(result).contains(recommendations);
        assertThat(cache.getAccessCount()).isEqualTo(1);
        assertThat(cache.getLastAccessedAt()).isEqualTo(NOW);
        verify(cacheRepository).save(cache);
    }

    @Test
    void noDatabaseMatchReturnsEmpty() {
        float[] queryVector = {0.0f, 1.0f};
        when(cacheRepository.findBestMatch(queryVector, 0.98))
                .thenReturn(Optional.empty());

        var result = semanticCacheService.findCachedResult(
                "요리 책 추천",
                queryVector
        );

        assertThat(result).isEmpty();
    }

    @Test
    void saveSerializesRecommendationsAndUsesThirtyMinuteTtl() {
        semanticCacheService.save(
                "자바 책 추천",
                new float[]{1.0f, 2.0f},
                recommendations()
        );

        verify(cacheRepository).save(
                org.mockito.ArgumentMatchers.argThat(cache ->
                        cache.getQuery().equals("자바 책 추천")
                                && cache.getTtlSeconds() == 1800
                                && cache.getResult().contains("\"id\":1")
                                && cache.getCreatedAt().equals(NOW)
                )
        );
    }

    private List<BookAiRecommendationResponse> recommendations() {
        return List.of(
                new BookAiRecommendationResponse(
                        1L,
                        95,
                        "자바 입문에 적합합니다."
                )
        );
    }
}
