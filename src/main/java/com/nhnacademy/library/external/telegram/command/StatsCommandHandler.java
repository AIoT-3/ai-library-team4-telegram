package com.nhnacademy.library.external.telegram.command;

import com.nhnacademy.library.external.telegram.formatter.TelegramFeedbackFormatter;
import com.nhnacademy.library.external.telegram.gateway.TelegramFeedbackGateway;
import com.nhnacademy.library.external.telegram.sender.TelegramMessageSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.bots.AbsSender;

@Component
@RequiredArgsConstructor
public class StatsCommandHandler implements TelegramCommandHandler {

    private final TelegramFeedbackGateway gateway;
    private final TelegramFeedbackFormatter feedbackFormatter;
    private final TelegramMessageSender messageSender;

    @Override
    public boolean supports(String text) {
        return text != null && (
                text.equals("/stats")
                        || text.startsWith("/stats ")
        );
    }

    @Override
    public void handle(AbsSender sender, Long chatId, String text) {
        String query = text.substring("/stats".length()).trim();

        if (query.isBlank()) {
            messageSender.sendMessage(sender, chatId, "사용법: /stats 검색어");
            return;
        }

        messageSender.sendMessage(
                sender,
                chatId,
                feedbackFormatter.formatQueryStats(
                        query,
                        gateway.getQueryFeedbackStats(query)
                )
        );
    }
}