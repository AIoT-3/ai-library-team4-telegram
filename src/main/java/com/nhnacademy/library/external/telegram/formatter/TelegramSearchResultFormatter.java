package com.nhnacademy.library.external.telegram.formatter;

import com.nhnacademy.library.core.assistant.dto.AssistantBookAnswer;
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

    public String formatBook(int index, AssistantBookAnswer answer) {
        StringBuilder message = new StringBuilder()
                .append(index)
                .append(". ")
                .append(answer.answer());

        return message.toString();
    }
}
