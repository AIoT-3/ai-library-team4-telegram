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
