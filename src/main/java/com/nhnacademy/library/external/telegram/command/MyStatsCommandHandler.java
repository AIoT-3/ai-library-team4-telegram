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

    /**
     * /mystats 명령어만 처리한다.
     */
    @Override
    public boolean supports(String text) {
        return "/mystats".equals(text);
    }

    /**
     * 현재 Telegram 사용자가 남긴 최근 피드백 목록을 조회해 전송한다.
     */
    @Override
    public void handle(AbsSender sender, Long chatId, String text) {
        Long userId = chatId;

        messageSender.sendMessage(
                sender,
                chatId,
                feedbackFormatter.formatUserFeedback(
                        gateway.getUserFeedback(userId)
                )
        );
    }
}
