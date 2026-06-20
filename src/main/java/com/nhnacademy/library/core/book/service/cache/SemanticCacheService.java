package com.nhnacademy.library.core.book.service.cache;

import com.nhnacademy.library.core.book.domain.BookSearchCache;
import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.repository.BookSearchCacheRepository;
import com.nhnacademy.library.core.book.util.VectorSimilarity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class SemanticCacheService {

    private static final double SIMILARITY_THRESHOLD = 0.98;
    private static final Duration CACHE_TTL = Duration.ofMinutes(30);

    private final BookSearchCacheRepository cacheRepository;

    public Optional<List<BookAiRecommendationResponse>> findCachedResult(
            String question, // 사용자 입력
            float[] questionVector // 임베딩 벡터
    ) {
        Instant now = Instant.now(); // 시간 구하기

        for (BookSearchCache cache : cacheRepository.findAll()) {
            if (cache.createdAt().plus(CACHE_TTL).isBefore(now)) {
                cacheRepository.delete(cache);
                continue;
            } // 저장된 캐시를 확인
            // 캐시 생성 시각에  TTL 시간을 더한 시간이 현재보다 이전이면 만료된 캐시.

            double similarity = VectorSimilarity.cosine(
                    questionVector,
                    cache.questionVector()
            ); // 코사인 유사도 계산

            if (similarity >= SIMILARITY_THRESHOLD) {
                log.info(
                        "[시맨틱 캐시 Hit] 질문={}, 캐시 질문={}, 유사도={}",
                        question,
                        cache.question(),
                        similarity
                );
                return Optional.of(cache.recommendations());
            } // 유사도가 0.98이상인 경우 캐시 hit
        }

        log.info("[시맨틱 캐시 Miss] 질문={}", question);
        return Optional.empty();
    }  // 유사한 캐시가 없으면 empty / 캐시 miss

    public void save(
            String question,
            float[] questionVector,
            List<BookAiRecommendationResponse> recommendations
    ) {
        cacheRepository.save(new BookSearchCache(
                question,
                questionVector,
                recommendations,
                Instant.now()
        ));
    }

}
