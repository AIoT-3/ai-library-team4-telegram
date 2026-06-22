package com.nhnacademy.library.batch.init.event;

import com.nhnacademy.library.core.book.service.rag.BookRagService;
import com.nhnacademy.library.core.config.PopularQueries;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * 애플리케이션 시작 후 인기 질문의 RAG 추천 결과를 미리 생성하는 캐시 웜업 리스너입니다.
 *
 * 직접 검색하거나 캐시 형식을 조립하지 않고 {@link BookRagService}의 전체 RAG 흐름을
 * 호출하여 질문 임베딩, 추천 생성, 시맨틱 캐시 저장을 동일한 방식으로 처리합니다.
 */
@Component
@ConditionalOnProperty(
        name = "cache.warmup.enabled",
        havingValue = "true",
        matchIfMissing = true
)
@RequiredArgsConstructor
@Slf4j
public class BookSearchEventListener {

    private final BookRagService bookRagService;

    @Async
    @EventListener(ApplicationReadyEvent.class)
    public void warmUpCache() {
        log.info("=== 캐시 웜업 시작 ===");

        int successCount = 0;
        int failureCount = 0;

        for (PopularQueries popularQuery : PopularQueries.values()) {
            String query = popularQuery.getQuery();

            try {
                log.info("웜업: {}", query);
                bookRagService.recommendBooks(query);
                successCount++;
            } catch (Exception exception) {
                failureCount++;
                log.error("웜업 실패: {}", query, exception);
            }
        }

        log.info(
                "=== 캐시 웜업 완료: 성공 {}건, 실패 {}건 ===",
                successCount,
                failureCount
        );
    }
}
