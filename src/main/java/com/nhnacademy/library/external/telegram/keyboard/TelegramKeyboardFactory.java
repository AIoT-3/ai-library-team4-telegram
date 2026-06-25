package com.nhnacademy.library.external.telegram.keyboard;

import com.nhnacademy.library.core.feedback.domain.FeedbackType;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.InlineKeyboardMarkup;
import org.telegram.telegrambots.meta.api.objects.replykeyboard.buttons.InlineKeyboardButton;

import java.util.List;

/**
 * 도서별 GOOD/BAD 피드백 버튼을 생성합니다.
 */
@Component
public class TelegramKeyboardFactory {

    private static final String CALLBACK_PREFIX = "fb";

    /**
     * 추천 도서 메시지에 붙일 GOOD/BAD Inline Keyboard를 생성한다.
     */
    public InlineKeyboardMarkup createFeedbackKeyboard(
            Long searchSessionId,
            Long bookId
    ) {
        InlineKeyboardButton goodButton = InlineKeyboardButton.builder()
                .text("👍")
                .callbackData(createCallbackData(
                        searchSessionId,
                        bookId,
                        FeedbackType.GOOD
                ))
                .build();

        InlineKeyboardButton badButton = InlineKeyboardButton.builder()
                .text("👎")
                .callbackData(createCallbackData(
                        searchSessionId,
                        bookId,
                        FeedbackType.BAD
                ))
                .build();

        return InlineKeyboardMarkup.builder()
                .keyboard(List.of(List.of(goodButton, badButton)))
                .build();
    }

    /**
     * 피드백 저장에 필요한 검색 세션, 도서, 타입을 Callback 데이터로 직렬화한다.
     */
    private String createCallbackData(
            Long searchSessionId,
            Long bookId,
            FeedbackType type
    ) {
        if (searchSessionId == null || searchSessionId <= 0) {
            throw new IllegalArgumentException(
                    "검색 세션 ID는 양수여야 합니다."
            );
        }
        if (bookId == null || bookId <= 0) {
            throw new IllegalArgumentException(
                    "도서 ID는 양수여야 합니다."
            );
        }

        return String.join(
                ":",
                CALLBACK_PREFIX,
                searchSessionId.toString(),
                bookId.toString(),
                type.name()
        );
    }
}
