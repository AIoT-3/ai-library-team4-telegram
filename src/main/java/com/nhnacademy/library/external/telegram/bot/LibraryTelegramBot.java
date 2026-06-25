package com.nhnacademy.library.external.telegram.bot;

import com.nhnacademy.library.external.telegram.callback.FeedbackCallbackHandler;
import com.nhnacademy.library.external.telegram.config.TelegramBotProperties;
import com.nhnacademy.library.external.telegram.router.TelegramCommandRouter;
import com.nhnacademy.library.external.telegram.usecase.TelegramBookSearchUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.objects.Update;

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
    private final FeedbackCallbackHandler feedbackCallbackHandler;
    private final TelegramCommandRouter commandRouter;
    private final TelegramBookSearchUseCase bookSearchUseCase;

    /**
     * Telegram Update를 피드백 Callback, Slash Command, 자연어 검색으로 분기한다.
     */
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

        if (text.startsWith("/")) {
            commandRouter.route(this, chatId, text);
            return;
        }

        bookSearchUseCase.search(this, chatId, text);
    }

    @Override
    public String getBotUsername() {
        return properties.username();
    }

    @Override
    public String getBotToken() {
        return properties.token();
    }
}
