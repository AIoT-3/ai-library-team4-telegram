package com.nhnacademy.library.external.telegram.command;

import org.telegram.telegrambots.meta.bots.AbsSender;

public interface TelegramCommandHandler {

    /**
     * 이 Handler가 입력된 Telegram 명령어를 처리할 수 있는지 판단한다.
     */
    boolean supports(String text);

    /**
     * 지원하는 Telegram 명령어의 실제 동작을 수행한다.
     */
    void handle(AbsSender sender, Long chatId, String text);
}
