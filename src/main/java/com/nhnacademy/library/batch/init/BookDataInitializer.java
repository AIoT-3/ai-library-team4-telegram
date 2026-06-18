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
        int parsedCount = csvBookParser.parse(bookFile);
        log.info(
                "도서 CSV 초기화를 완료했습니다. parsed={}, saved={}",
                parsedCount,
                bookRepository.count()
        );
    }
}
