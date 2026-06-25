package com.nhnacademy.library.external.telegram.callback;

import com.nhnacademy.library.core.feedback.domain.FeedbackType;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackRequest;
import com.nhnacademy.library.external.telegram.gateway.TelegramFeedbackGateway;
import com.nhnacademy.library.external.telegram.sender.TelegramMessageSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.api.objects.CallbackQuery;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.bots.AbsSender;

/**
 * Telegram Inline Keyboard의 피드백 Callback을 처리합니다.
 * CALLBACK_PART_COUNT= Inline Keybaord callback data 파싱 형식 검증
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FeedbackCallbackHandler {

    private static final String CALLBACK_PREFIX = "fb";
    private static final int CALLBACK_PART_COUNT = 4;

    private final TelegramFeedbackGateway gateway;
    private final TelegramMessageSender messageSender;

    /**
     * GOOD/BAD 버튼 Callback을 피드백 저장 요청으로 변환해 처리한다.
     */
    public void handle(AbsSender bot, Update update) {
        CallbackQuery callback = update.getCallbackQuery();

        try {
            FeedbackRequest request = parse(callback);
            gateway.recordFeedback(request);

            String resultMessage = request.type() == FeedbackType.GOOD
                    ? "👍 저장했습니다."
                    : "👎 저장했습니다.";

            messageSender.answerCallback(
                    bot,
                    callback.getId(),
                    resultMessage,
                    false
            );
        } catch (IllegalArgumentException exception) {
            log.warn(
                    "[Telegram] 잘못된 피드백 Callback: data={}",
                    callback == null ? null : callback.getData(),
                    exception
            );
            answerError(bot, callback, exception.getMessage());
        } catch (RuntimeException exception) {
            log.error(
                    "[Telegram] 피드백 저장 실패: data={}",
                    callback == null ? null : callback.getData(),
                    exception
            );
            answerError(
                    bot,
                    callback,
                    "피드백 처리 중 오류가 발생했습니다."
            );
        }
    }

    /**
     * fb:{searchSessionId}:{bookId}:{type} 형식의 Callback 데이터를 파싱한다.
     */
    private FeedbackRequest parse(CallbackQuery callback) {
        if (callback == null
                || callback.getMessage() == null
                || callback.getData() == null) {
            throw new IllegalArgumentException(
                    "피드백 Callback 정보가 올바르지 않습니다."
            );
        }
        // CALLBACK 형식 검증
        // fb:{searchSessionId}:{bookId}:{type}
        String[] parts = callback.getData().split(":");
        if (parts.length != CALLBACK_PART_COUNT
                || !CALLBACK_PREFIX.equals(parts[0])) {
            throw new IllegalArgumentException(
                    "지원하지 않는 Callback 형식입니다."
            );
        }

        try {
            return new FeedbackRequest(
                    callback.getMessage().getChatId(),
                    Long.parseLong(parts[1]),
                    Long.parseLong(parts[2]),
                    FeedbackType.valueOf(parts[3])
            );
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    "Callback의 ID 형식이 올바르지 않습니다.",
                    exception
            );
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                    "Callback의 피드백 유형이 올바르지 않습니다.",
                    exception
            );
        }
    }

    private void answerError(
            AbsSender bot,
            CallbackQuery callback,
            String message
    ) {
        if (callback == null || callback.getId() == null) {
            return;
        }
        messageSender.answerCallback(
                bot,
                callback.getId(),
                message,
                true
        );
    }
}
