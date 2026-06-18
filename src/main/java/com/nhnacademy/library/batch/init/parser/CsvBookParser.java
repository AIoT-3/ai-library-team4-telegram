package com.nhnacademy.library.batch.init.parser;

import com.nhnacademy.library.batch.init.dto.BookRawData;
import com.nhnacademy.library.batch.init.event.BookParsedEvent;
import com.nhnacademy.library.batch.init.event.BookParsingCompleteEvent;
import lombok.RequiredArgsConstructor;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.commons.io.input.BOMInputStream;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class CsvBookParser {

    private final ApplicationEventPublisher eventPublisher;

    public int parse(String filePath) throws IOException {
        ClassPathResource resource = new ClassPathResource(filePath);
        // Byte Order Mark를 제거해서 읽는 입력 스트림 사용
        // BOM이 있으면 제거 없으면 그대로 전달
        try (
                BOMInputStream inputStream = BOMInputStream.builder()
                        .setInputStream(resource.getInputStream())
                        .get();

                Reader reader = new InputStreamReader(
                        inputStream,
                        StandardCharsets.UTF_8
                );
                // DEFAULT -> 문법 정의 개념
                // SEQ_NO, TITLE_NM
                // "1", "자바, 프로그래밍 입문"
                // SEQ_NO = 1
                // TITLE_NM = 자바, 프로그래밍 입문
                CSVParser csvParser = CSVFormat.DEFAULT.builder()
                        .setHeader() // 첫 행을 헤더로 사용
                        .setSkipHeaderRecord(true) // 헤더를 데이터에서 제외
                        .setIgnoreEmptyLines(true) // 빈 줄 무시
                        .setTrim(true) // 앞뒤 공백 제거
                        .get()
                        .parse(reader)
        ) {
            int parsedCount = 0;

            for (CSVRecord record : csvParser) {
                BookRawData book = toBookRawData(record);

                if (!isValid(book)) {
                    continue;
                }

                eventPublisher.publishEvent(
                        new BookParsedEvent(book)
                );

                parsedCount++;
            }

            eventPublisher.publishEvent(new BookParsingCompleteEvent());
            return parsedCount;
        }
    }

    private BookRawData toBookRawData(CSVRecord record) {
        BookRawData book = new BookRawData();

        book.setSequenceNo(parseLong(record.get("SEQ_NO")));
        book.setIsbn(record.get("ISBN_THIRTEEN_NO"));
        book.setVolumeTitle(record.get("VLM_NM"));
        book.setTitle(record.get("TITLE_NM"));
        book.setAuthorName(record.get("AUTHR_NM"));
        book.setPublisherName(record.get("PUBLISHER_NM"));
        book.setFirstPublishDate(record.get("PBLICTE_DE"));
        book.setAdditionalSymbolName(record.get("ADTION_SMBL_NM"));
        book.setPrice(record.get("PRC_VALUE"));
        book.setBookContent(record.get("BOOK_INTRCN_CN"));
        book.setImageUrl(record.get("IMAGE_URL"));
        book.setKdcName(record.get("KDC_NM"));
        book.setSubtitle(record.get("TITLE_SBST_NM"));
        book.setAuthorSubstanceName(record.get("AUTHR_SBST_NM"));
        book.setEditionPublishDate(record.get("TWO_PBLICTE_DE"));
        book.setInternetBookstoreBookExists(
                record.get("INTNT_BOOKST_BOOK_EXST_AT")
        );
        book.setPortalSiteBookExists(
                record.get("PORTAL_SITE_BOOK_EXST_AT")
        );
        book.setIsbnNo(record.get("ISBN_NO"));

        return book;
    }

    private boolean isValid(BookRawData book) {
        return book.getTitle() != null
                && !book.getTitle().isBlank();
    }

    private Long parseLong(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return Long.valueOf(value);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
