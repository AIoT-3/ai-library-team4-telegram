package com.nhnacademy.library.external.telegram.command;

import com.nhnacademy.library.external.telegram.formatter.TelegramFeedbackFormatter;
import com.nhnacademy.library.external.telegram.gateway.TelegramFeedbackGateway;
import com.nhnacademy.library.external.telegram.sender.TelegramMessageSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.bots.AbsSender;

@Component
@RequiredArgsConstructor
public class MyStatsCommandHandler implements TelegramCommandHandler {

    private final TelegramFeedbackGateway gateway;
    private final TelegramFeedbackFormatter feedbackFormatter;
    private final TelegramMessageSender messageSender;

    @Override
    public boolean supports(String text) {
        return text != null && (
                text.equals("/mystats") || text.startsWith("/mystats ")
        );
    }

    @Override
    public void handle(AbsSender sender, Long chatId, String text) {
        messageSender.sendMessage(
                sender,
                chatId,
                feedbackFormatter.formatUserFeedback(
                        gateway.getUserFeedback(chatId)
                )
        );
    }
}