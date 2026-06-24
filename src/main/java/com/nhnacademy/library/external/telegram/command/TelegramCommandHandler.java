package com.nhnacademy.library.external.telegram.command;

import org.telegram.telegrambots.meta.bots.AbsSender;

public interface TelegramCommandHandler {

    boolean supports(String text);

    void handle(AbsSender sender, Long chatId, String text);
}