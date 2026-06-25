package com.nhnacademy.library.core.book.service.embedding;

import com.nhnacademy.library.core.book.repository.BookEmbeddingJdbcRepository;
import com.nhnacademy.library.core.book.service.embedding.BookEmbeddingService.EmbeddingBatchResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.Assert;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@Component
@ConditionalOnProperty(name = "embedding.backfill.enabled", havingValue = "true")
public class EmbeddingBackfillRunner implements ApplicationRunner {

    private static final int PROGRESS_LOG_INTERVAL_BATCHES = 100;

    private final BookEmbeddingService bookEmbeddingService;
    private final BookEmbeddingJdbcRepository bookEmbeddingJdbcRepository;
    private final int concurrency;
    private final int batchSize;

    public EmbeddingBackfillRunner(
            BookEmbeddingService bookEmbeddingService,
            BookEmbeddingJdbcRepository bookEmbeddingJdbcRepository,
            @Value("${embedding.backfill.concurrency:4}") int concurrency,
            @Value("${embedding.backfill.batch-size:16}") int batchSize
    ) {
        Assert.isTrue(concurrency > 0, "embedding.backfill.concurrency는 1 이상이어야 합니다.");
        Assert.isTrue(batchSize > 0, "embedding.backfill.batch-size는 1 이상이어야 합니다.");
        this.bookEmbeddingService = bookEmbeddingService;
        this.bookEmbeddingJdbcRepository = bookEmbeddingJdbcRepository;
        this.concurrency = concurrency;
        this.batchSize = batchSize;
    }

    @Override
    public void run(ApplicationArguments args) {
        long targetCount = bookEmbeddingJdbcRepository.countPending();
        long startedAt = System.nanoTime();
        long generatedCount = 0L;
        long apiRequestCount = 0L;
        long lastProcessedId = Long.MIN_VALUE;
        int processedBatches = 0;

        log.info(
                "임베딩 backfill을 시작합니다. target={}, concurrency={}, batchSize={}, fetchSize={}",
                targetCount,
                concurrency,
                batchSize,
                concurrency * batchSize
        );

        try (ExecutorService executor = Executors.newFixedThreadPool(
                concurrency,
                Thread.ofPlatform().name("embedding-backfill-", 0).factory()
        )) {
            while (true) {
                EmbeddingBatchResult result = bookEmbeddingService.processNextBatch(
                        lastProcessedId,
                        executor
                );

                if (result.processedCount() == 0) {
                    break;
                }

                generatedCount += result.processedCount();
                apiRequestCount += result.apiRequestCount();
                lastProcessedId = result.lastProcessedId();
                processedBatches++;

                if (processedBatches % PROGRESS_LOG_INTERVAL_BATCHES == 0) {
                    log.info(
                            "임베딩 backfill 진행 중: generated={} / {}",
                            generatedCount,
                            targetCount
                    );
                }
            }
        }

        double elapsedSeconds = (System.nanoTime() - startedAt) / 1_000_000_000.0;
        double throughput = elapsedSeconds == 0.0 ? 0.0 : generatedCount / elapsedSeconds;

        log.info(
                "EMBEDDING_BACKFILL_RESULT target={} generated={} concurrency={} batchSize={} "
                        + "apiRequests={} elapsedSeconds={} throughputRowsPerSecond={}",
                targetCount,
                generatedCount,
                concurrency,
                batchSize,
                apiRequestCount,
                String.format(Locale.ROOT, "%.3f", elapsedSeconds),
                String.format(Locale.ROOT, "%.3f", throughput)
        );
    }
}
