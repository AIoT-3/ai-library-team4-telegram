package com.nhnacademy.library.core.book.service.cache;

import com.nhnacademy.library.core.book.domain.BookSearchCache;
import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.repository.BookSearchCacheRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 질문 임베딩을 기준으로 RAG 추천 결과의 시맨틱 캐시를 조회하고 저장하는 서비스입니다.
 *
 * pgvector 저장소에 유사도 검색을 요청하고, 캐시 Hit 시 JSON 결과 복원과 접근 통계
 * 갱신을 수행합니다. 캐시 Miss 결과는 TTL과 함께 PostgreSQL에 저장합니다.
 */
@Service
@Slf4j
public class SemanticCacheService {

    private static final double SIMILARITY_THRESHOLD = 0.98;
    private static final int CACHE_TTL_SECONDS = 30 * 60;

    private final BookSearchCacheRepository cacheRepository;
    private final RecommendationCacheCodec cacheCodec;
    private final Clock clock;

    @Autowired
    public SemanticCacheService(
            BookSearchCacheRepository cacheRepository,
            RecommendationCacheCodec cacheCodec
    ) {
        this(cacheRepository, cacheCodec, Clock.systemUTC());
    }

    SemanticCacheService(
            BookSearchCacheRepository cacheRepository,
            RecommendationCacheCodec cacheCodec,
            Clock clock
    ) {
        this.cacheRepository = cacheRepository;
        this.cacheCodec = cacheCodec;
        this.clock = clock;
    }

    @Transactional
    public Optional<List<BookAiRecommendationResponse>> findCachedResult(
            String question,
            float[] questionVector
    ) {
        Optional<BookSearchCache> matchedCache =
                cacheRepository.findBestMatch(
                        questionVector,
                        SIMILARITY_THRESHOLD
                );

        if (matchedCache.isEmpty()) {
            log.info("[시맨틱 캐시 Miss] 질문={}", question);
            return Optional.empty();
        }

        BookSearchCache cache = matchedCache.get();
        List<BookAiRecommendationResponse> cachedRecommendations =
                cacheCodec.decode(cache.getResult());
        if (cachedRecommendations.isEmpty()) {
            cacheRepository.delete(cache);
            log.info(
                    "[시맨틱 캐시 무효화] 빈 추천 결과 삭제: 질문={}",
                    cache.getQuery()
            );
            return Optional.empty();
        }

        cache.recordAccess(OffsetDateTime.now(clock));
        cacheRepository.save(cache);

        log.info(
                "[시맨틱 캐시 Hit] 질문={}, 캐시 질문={}, 기준 유사도={}",
                question,
                cache.getQuery(),
                SIMILARITY_THRESHOLD
        );

        return Optional.of(cachedRecommendations);
    }

    @Transactional
    public void save(
            String question,
            float[] questionVector,
            List<BookAiRecommendationResponse> recommendations
    ) {
        BookSearchCache cache = BookSearchCache.create(
                question,
                questionVector,
                cacheCodec.encode(recommendations),
                OffsetDateTime.now(clock),
                CACHE_TTL_SECONDS
        );

        cacheRepository.save(cache);
    }
}
