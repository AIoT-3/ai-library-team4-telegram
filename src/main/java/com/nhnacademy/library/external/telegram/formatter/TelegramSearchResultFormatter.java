package com.nhnacademy.library.external.telegram.formatter;

import com.nhnacademy.library.core.book.dto.BookRecommendationDetails;
import org.springframework.stereotype.Component;


/**
 * Telegram에 전송할 도서 검색 결과 메시지를 생성합니다.
 */
@Component
public class TelegramSearchResultFormatter {

    public String formatHeader(String keyword, int resultCount) {
        return '"' +
                keyword +
                "\" 검색 결과 " +
                resultCount +
                "건";
    }

    public String formatBook(int index, BookRecommendationDetails book) {
        StringBuilder message = new StringBuilder()
                .append(index)
                .append(". ")
                .append(book.title());

        if (hasText(book.authorName())) {
            message.append("\n저자: ").append(book.authorName());
        }
        if (hasText(book.publisherName())) {
            message.append("\n출판사: ").append(book.publisherName());
        }
        message.append("\nAI 관련도: ")
                .append(book.relevance())
                .append("점");

        if (hasText(book.why())) {
            message.append("\n추천 사유: ").append(book.why());
        }

        return message.toString();
    }

    private boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
