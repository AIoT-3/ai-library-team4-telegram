package com.nhnacademy.library.batch.init.service;

import com.nhnacademy.library.batch.init.dto.BookRawData;
import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.repository.BookRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookBatchService {

    @Value("${init.batch-size:1000}")
    private int batchSize;

    private static final DateTimeFormatter COMPACT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd");

    private final BookRepository bookRepository;
    private final EntityManager entityManager;

    @Transactional
    public void initializeBooks(List<BookRawData> rawBooks) {
        long startedAt = System.nanoTime();

        if (rawBooks == null || rawBooks.isEmpty()) {
            log.info("저장할 도서가 없습니다.");
            return;
        }

        List<BookRawData> uniqueBooks = removeDuplicatesByIsbn(rawBooks);
        int total = uniqueBooks.size();

        log.info(
                "도서 {}권 중 유효한 ISBN 기준 {}권을 배치 크기 {}로 저장 시작",
                rawBooks.size(),
                total,
                batchSize
        );

        for (int start = 0; start < total; start += batchSize) {
            int end = Math.min(start + batchSize, total);
            List<Book> books = convertToEntities(uniqueBooks.subList(start, end));

            bookRepository.saveAll(books);
            bookRepository.flush();

            // 다음 배치에서 이전 엔티티를 계속 관리하지 않도록 메모리에서 분리한다.
            entityManager.clear();

            log.info("{} / {} 저장 완료", end, total);
        }

        long elapsedMillis = (System.nanoTime() - startedAt) / 1_000_000;
        log.info(
                "모든 도서 저장 완료: batchSize={}, total={}, elapsed={}ms",
                batchSize,
                total,
                elapsedMillis
        );
    }

    private List<BookRawData> removeDuplicatesByIsbn(List<BookRawData> rawBooks) {
        Map<String, BookRawData> booksByIsbn = new HashMap<>();

        for (BookRawData rawBook : rawBooks) {
            if (!isValid(rawBook)) {
                continue;
            }

            String isbn = rawBook.getIsbn().trim();

            // 같은 ISBN이 다시 나오면 먼저 읽은 데이터를 유지한다.
            booksByIsbn.putIfAbsent(isbn, rawBook);
        }

        return new ArrayList<>(booksByIsbn.values());
    }

    private boolean isValid(BookRawData rawBook) {
        return rawBook != null // 도서 객체가 있고
                && rawBook.getIsbn() != null // isbn이 있고
                && !rawBook.getIsbn().isBlank() // 공백이 아님
                && rawBook.getTitle() != null // 제목이 있고
                && !rawBook.getTitle().isBlank(); // 공백이 아님
    }

    private List<Book> convertToEntities(List<BookRawData> rawBooks) {
        List<Book> books = new ArrayList<>(rawBooks.size());

        for (BookRawData rawBook : rawBooks) {
            books.add(new Book(
                    rawBook.getSequenceNo(),
                    rawBook.getIsbn().trim(),
                    trimToNull(rawBook.getVolumeTitle()),
                    rawBook.getTitle().trim(),
                    trimToNull(rawBook.getAuthorName()),
                    trimToNull(rawBook.getPublisherName()),
                    parseDate(rawBook.getFirstPublishDate()),
                    trimToNull(rawBook.getAdditionalSymbolName()),
                    parsePrice(rawBook.getPrice()),
                    trimToNull(rawBook.getImageUrl()),
                    trimToNull(rawBook.getBookContent()),
                    trimToNull(rawBook.getKdcName()),
                    trimToNull(rawBook.getSubtitle()),
                    trimToNull(rawBook.getAuthorSubstanceName()),
                    parseDate(rawBook.getEditionPublishDate()),
                    trimToNull(rawBook.getInternetBookstoreBookExists()),
                    trimToNull(rawBook.getPortalSiteBookExists()),
                    trimToNull(rawBook.getIsbnNo())
            ));
        }

        return books;
    }

    private String trimToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private BigDecimal parsePrice(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }

        String price = value.trim().replace(",", "");

        try {
            return new BigDecimal(price);
        } catch (NumberFormatException exception) {
            log.debug("가격 변환 실패: {}", value);
            return null;
        }
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        String date = value.trim();

        // "2011-11-18 +09" 같은 값 처리
        if (date.length() >= 10 && date.substring(0, 10).matches("\\d{4}-\\d{2}-\\d{2}")) {
            date = date.substring(0, 10);
        }

        try {
            if (date.matches("\\d{8}")) {
                return LocalDate.parse(date, COMPACT_DATE_FORMAT);
            }

            return LocalDate.parse(date);
        } catch (DateTimeParseException exception) {
            log.debug("출판일 변환 실패: {}", value);
            return null;
        }
    }
}