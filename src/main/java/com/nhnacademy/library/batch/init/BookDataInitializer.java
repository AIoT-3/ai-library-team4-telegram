package com.nhnacademy.library.batch.init;

import com.nhnacademy.library.batch.init.parser.CsvBookParser;
import com.nhnacademy.library.core.book.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "init.enabled", havingValue = "true")
public class BookDataInitializer implements ApplicationRunner {

    private final CsvBookParser csvBookParser;
    private final BookRepository bookRepository;

    @Value("${init.book-file}")
    private String bookFile;

    @Value("${init.batch-size:1000}")
    private int batchSize;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        long existingCount = bookRepository.count();

        if (existingCount > 0) {
            log.warn(
                    "도서 초기화를 건너뜁니다. books 테이블에 이미 {}건이 있습니다.",
                    existingCount
            );
            return;
        }

        log.info("도서 CSV 초기화를 시작합니다. file={}", bookFile);
        long startedAt = System.nanoTime();
        int parsedCount = csvBookParser.parse(bookFile);
        long savedCount = bookRepository.count();
        long elapsedNanos = System.nanoTime() - startedAt;
        double elapsedSeconds = elapsedNanos / 1_000_000_000.0;
        double throughput = savedCount / elapsedSeconds;

        log.info(
                "도서 CSV 초기화를 완료했습니다. parsed={}, saved={}",
                parsedCount,
                savedCount
        );
        log.info(
                "BATCH_IMPORT_RESULT file={} batchSize={} parsed={} saved={} "
                        + "elapsedSeconds={} throughputRowsPerSecond={}",
                bookFile,
                batchSize,
                parsedCount,
                savedCount,
                String.format(java.util.Locale.ROOT, "%.3f", elapsedSeconds),
                String.format(java.util.Locale.ROOT, "%.1f", throughput)
        );
    }
}
