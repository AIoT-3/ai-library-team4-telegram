package com.nhnacademy.library.core.book.service.cache;

import com.nhnacademy.library.core.book.domain.BookSearchCache;
import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.repository.InMemoryBookSearchCacheRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SemanticCacheServiceTest {

    private InMemoryBookSearchCacheRepository cacheRepository;
    private SemanticCacheService semanticCacheService;

    @BeforeEach
    void setUp() {
        cacheRepository = new InMemoryBookSearchCacheRepository();
        semanticCacheService = new SemanticCacheService(cacheRepository);
    }

    @Test
    void similarQuestionReturnsCachedResult() {
        List<BookAiRecommendationResponse> recommendations = recommendations();

        semanticCacheService.save(
                "자바 책 추천",
                new float[]{1.0f, 2.0f, 3.0f},
                recommendations
        );

        var result = semanticCacheService.findCachedResult(
                "자바 도서 추천",
                new float[]{2.0f, 4.0f, 6.0f}
        );

        assertThat(result).contains(recommendations);
    }

    @Test
    void differentQuestionReturnsEmpty() {
        semanticCacheService.save(
                "자바 책 추천",
                new float[]{1.0f, 0.0f},
                recommendations()
        );

        var result = semanticCacheService.findCachedResult(
                "요리 책 추천",
                new float[]{0.0f, 1.0f}
        );

        assertThat(result).isEmpty();
    }

    @Test
    void expiredCacheIsDeletedAndNotReturned() {
        cacheRepository.save(new BookSearchCache(
                "자바 책 추천",
                new float[]{1.0f, 2.0f},
                recommendations(),
                Instant.now().minus(31, ChronoUnit.MINUTES)
        ));

        var result = semanticCacheService.findCachedResult(
                "자바 도서 추천",
                new float[]{1.0f, 2.0f}
        );

        assertThat(result).isEmpty();
        assertThat(cacheRepository.findAll()).isEmpty();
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
