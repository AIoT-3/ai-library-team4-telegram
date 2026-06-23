package com.nhnacademy.library.core.book.service.embedding;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "scheduler.embedding.enabled", havingValue = "true")
public class EmbeddingScheduler {

    private final BookEmbeddingService bookEmbeddingService;

    /**
     * 이전 작업이 완전히 끝난 후, 지정한 시간만큼 기다렸다가 다음 작업을 실행합니다.
     */
    @Scheduled(fixedDelayString = "${scheduler.embedding.fixed-delay:5000}")
    public void generateEmbeddings() {
        bookEmbeddingService.generateEmbeddings();
    }
}