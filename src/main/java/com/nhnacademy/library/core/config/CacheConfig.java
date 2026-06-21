package com.nhnacademy.library.core.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * 동일한 질문의 RAG 추천 결과를 저장하는 Caffeine 로컬 캐시를 설정합니다.
 *
 * <p>정확히 같은 질문에 대한 L1 캐시로 사용되며, 애플리케이션 재시작 시 초기화됩니다.
 * 의미가 유사한 질문의 영속 캐시는 PostgreSQL 기반 시맨틱 캐시가 담당합니다.</p>
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String BOOK_RECOMMENDATIONS_CACHE = "bookRecommendations";

    /**
     *  최대 저장 갯수: 500개
     *  TTL = 30분 지정
     * @return
     */
    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager cacheManager =
                new CaffeineCacheManager(BOOK_RECOMMENDATIONS_CACHE);

        cacheManager.setCaffeine(
                Caffeine.newBuilder()
                        .expireAfterWrite(Duration.ofMinutes(30))
                        .maximumSize(500)
                        .recordStats()
        );

        return cacheManager;
    }
}
