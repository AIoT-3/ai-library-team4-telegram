package com.nhnacademy.library.core.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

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
