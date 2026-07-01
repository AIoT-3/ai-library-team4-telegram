package com.nhnacademy.library.external.telegram.usecase;

import com.nhnacademy.library.core.assistant.dto.AssistantBookAnswer;
import com.nhnacademy.library.external.telegram.formatter.TelegramSearchResultFormatter;
import com.nhnacademy.library.external.telegram.gateway.AiLibraryAssistantGateway;
import com.nhnacademy.library.external.telegram.gateway.TelegramFeedbackGateway;
import com.nhnacademy.library.external.telegram.keyboard.TelegramKeyboardFactory;
import com.nhnacademy.library.external.telegram.sender.TelegramMessageSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.meta.bots.AbsSender;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TelegramBookSearchUseCase {

    private final AiLibraryAssistantGateway assistantGateway;
    private final TelegramFeedbackGateway gateway;
    private final TelegramSearchResultFormatter searchResultFormatter;
    private final TelegramKeyboardFactory keyboardFactory;
    private final TelegramMessageSender messageSender;

    /**
     * 자연어 검색을 RAG 추천으로 처리하고, 결과별 피드백 버튼을 붙여 전송한다.
     */
    public void search(AbsSender sender, Long chatId, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            messageSender.sendMessage(sender, chatId, "검색어를 입력해주세요.");
            return;
        }

        String normalizedKeyword = keyword.trim();

        try {
            List<AssistantBookAnswer> answers =
                    assistantGateway.ask(chatId, normalizedKeyword);

            if (answers.isEmpty()) {
                messageSender.sendMessage(sender, chatId, "검색 결과가 없습니다.");
                return;
            }

            boolean hasFeedbackTarget = answers.stream()
                    .anyMatch(this::hasValidBookId);
            Long searchSessionId = hasFeedbackTarget
                    ? gateway.createSearchSession(chatId, normalizedKeyword)
                    : null;

            if (hasFeedbackTarget) {
                messageSender.sendMessage(
                        sender,
                        chatId,
                        searchResultFormatter.formatHeader(normalizedKeyword, answers.size())
                );
            }

            for (int i = 0; i < answers.size(); i++) {
                AssistantBookAnswer answer = answers.get(i);

                if (!hasValidBookId(answer)) {
                    messageSender.sendMessage(
                            sender,
                            chatId,
                            searchResultFormatter.formatBook(i + 1, answer)
                    );
                    continue;
                }

                messageSender.sendMessage(
                        sender,
                        chatId,
                        searchResultFormatter.formatBook(i + 1, answer),
                        keyboardFactory.createFeedbackKeyboard(searchSessionId, answer.bookId())
                );
            }
        } catch (RuntimeException exception) {
            log.error("[Telegram] 검색 실패: keyword={}", normalizedKeyword, exception);
            messageSender.sendMessage(
                    sender,
                    chatId,
                    "검색 중 오류가 발생했습니다. 다시 시도해주세요."
            );
        }
    }

    private boolean hasValidBookId(AssistantBookAnswer answer) {
        return answer != null && answer.bookId() != null && answer.bookId() > 0;
    }
}
