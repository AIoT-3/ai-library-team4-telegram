package com.nhnacademy.library.external.telegram.config;

import com.nhnacademy.library.external.telegram.bot.LibraryTelegramBot;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.BotSession;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;

/**
 * Telegram Bot 기능에 필요한 설정을 활성화합니다.
 *
 * telegram.bot.enabled=true인 환경에서만 Telegram 설정 Bean을 등록합니다.
 * 실제 Bot 생성과 Telegram 세션 등록은 LibraryTelegramBot 구현 후 연결합니다.
 */
@Slf4j
@Configuration
@RequiredArgsConstructor
@ConditionalOnProperty(
        prefix = "telegram.bot",
        name = "enabled",
        havingValue = "true"
)
@EnableConfigurationProperties(TelegramBotProperties.class)
public class TelegramBotConfig {
    private final LibraryTelegramBot telegramBot;
    private final TelegramBotProperties properties;
    // Bot 세션 참조 유지
    private BotSession botSession;

    @EventListener(ApplicationReadyEvent.class)
    public void startBot() {
        try {
            TelegramBotsApi botsApi =
                    new TelegramBotsApi(DefaultBotSession.class);
            botSession = botsApi.registerBot(telegramBot); // Bot 세션 저장(내부 스레드 시작)
            log.info(
                    "[Telegram] Bot registered successfully: @{}", properties.username()
            );
        } catch (TelegramApiException e) {
            log.error("[Telegram] Bot registration failed", e);
        }
    }
    @PreDestroy
    public void stopBot() {
        if (botSession != null && botSession.isRunning()) {
            botSession.stop();
            log.info("[Telegram] Bot stopped successfully");
        }
    }
}
