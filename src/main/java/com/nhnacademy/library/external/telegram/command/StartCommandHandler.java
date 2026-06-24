package com.nhnacademy.library.external.telegram.command;

import com.nhnacademy.library.external.telegram.sender.TelegramMessageSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.bots.AbsSender;

@Component
@RequiredArgsConstructor
public class StartCommandHandler implements TelegramCommandHandler {

    private final TelegramMessageSender messageSender;

    @Override
    public boolean supports(String text) {
        return text != null && (
                text.equals("/start")
                        || text.startsWith("/start ")
        );
    }

    @Override
    public void handle(AbsSender sender, Long chatId, String text) {
        messageSender.sendMessage(
                sender,
                chatId,
                "AI 도서관 봇이 시작되었습니다.\n\n/help 를 입력하면 사용 가능한 명령어를 볼 수 있습니다."
        );
    }
}