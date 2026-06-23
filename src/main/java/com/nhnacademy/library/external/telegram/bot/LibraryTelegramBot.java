package com.nhnacademy.library.external.telegram.bot;

import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.dto.BookRecommendationDetails;
import com.nhnacademy.library.core.book.service.rag.BookRagService;
import com.nhnacademy.library.core.book.service.rag.BookRecommendationAssembler;
import com.nhnacademy.library.core.feedback.service.FeedbackService;
import com.nhnacademy.library.external.telegram.callback.FeedbackCallbackHandler;
import com.nhnacademy.library.external.telegram.config.TelegramBotProperties;
import com.nhnacademy.library.external.telegram.formatter.TelegramFeedbackFormatter;
import com.nhnacademy.library.external.telegram.formatter.TelegramSearchResultFormatter;
import com.nhnacademy.library.external.telegram.keyboard.TelegramKeyboardFactory;
import com.nhnacademy.library.external.telegram.sender.TelegramMessageSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.objects.Update;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "telegram.bot",
        name = "enabled",
        havingValue = "true"
)
public class LibraryTelegramBot extends TelegramLongPollingBot {

    private final TelegramBotProperties properties;
    private final BookRagService bookRagService;
    private final BookRecommendationAssembler recommendationAssembler;
    private final FeedbackService feedbackService;
    private final FeedbackCallbackHandler feedbackCallbackHandler;
    private final TelegramFeedbackFormatter feedbackFormatter;
    private final TelegramSearchResultFormatter searchResultFormatter;
    private final TelegramKeyboardFactory keyboardFactory;
    private final TelegramMessageSender messageSender;

    @Override
    public void onUpdateReceived(Update update) {
        if (update.hasCallbackQuery()) {
            feedbackCallbackHandler.handle(this, update);
            return;
        }

        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }

        Long chatId = update.getMessage().getChatId();
        String text = update.getMessage().getText();

        log.info("[Telegram] chatId={}, text={}", chatId, text);

        if ("/start".equals(text)) {
            messageSender.sendMessage(
                    this,
                    chatId,
                    "AI 도서관 봇이 시작되었습니다."
            );
            return;
        }

        if (text.startsWith("/stats")) {
            handleStatsCommand(chatId, text);
            return;
        }

        if ("/mystats".equals(text)) {
            messageSender.sendMessage(
                    this,
                    chatId,
                    feedbackFormatter.formatUserFeedback(
                            feedbackService.getUserFeedback(chatId)
                    )
            );
            return;
        }

        if (text.startsWith("/")) {
            messageSender.sendMessage(
                    this,
                    chatId,
                    "지원하지 않는 명령어입니다."
            );
            return;
        }

        handleSearch(chatId, text);
    }

    private void handleStatsCommand(Long chatId, String command) {
        String query = command.substring("/stats".length()).trim();
        if (query.isBlank()) {
            messageSender.sendMessage(
                    this,
                    chatId,
                    "사용법: /stats 검색어"
            );
            return;
        }

        messageSender.sendMessage(
                this,
                chatId,
                feedbackFormatter.formatQueryStats(
                        query,
                        feedbackService.getQueryFeedbackStats(query)
                )
        );
    }

    @Override
    public String getBotUsername() {
        return properties.username();
    }
    @Override
    public String getBotToken() {
        return properties.token();
    }
    // Telegram RAG 검색 처리
    private void handleSearch(Long chatId, String keyword) {
        if (keyword == null || keyword.isBlank()) {
            messageSender.sendMessage(this, chatId, "검색어를 입력해주세요.");
            return;
        }

        try {
            String normalizedKeyword = keyword.trim();
            List<BookAiRecommendationResponse> recommendations =
                    bookRagService.recommendBooks(normalizedKeyword);
            List<BookRecommendationDetails> books =
                    recommendationAssembler.assemble(recommendations);

            if (books.isEmpty()) {
                messageSender.sendMessage(this, chatId, "검색 결과가 없습니다.");
                return;
            }

            Long searchSessionId = feedbackService.createSearchSession(
                    chatId,
                    normalizedKeyword
            );

            messageSender.sendMessage(
                    this,
                    chatId,
                    searchResultFormatter.formatHeader(
                            normalizedKeyword,
                            books.size()
                    )
            );

            for (int i = 0; i < books.size(); i++) {
                BookRecommendationDetails book = books.get(i);
                messageSender.sendPhoto(
                        this,
                        chatId,
                        book.imageUrl(),
                        searchResultFormatter.formatBook(i + 1, book),
                        keyboardFactory.createFeedbackKeyboard(
                                searchSessionId,
                                book.id()
                        )
                );
            }
        } catch (RuntimeException e) {
            log.error("[Telegram] 검색 실패: keyword={}", keyword, e);
            messageSender.sendMessage(
                    this,
                    chatId,
                    "검색 중 오류가 발생했습니다. 다시 시도해주세요."
            );
        }
    }
}
