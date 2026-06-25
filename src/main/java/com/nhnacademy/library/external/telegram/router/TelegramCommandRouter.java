package com.nhnacademy.library.external.telegram.router;

import com.nhnacademy.library.external.telegram.command.TelegramCommandHandler;
import com.nhnacademy.library.external.telegram.sender.TelegramMessageSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.bots.AbsSender;

import java.util.List;

@Component
@RequiredArgsConstructor
public class TelegramCommandRouter {

    private final List<TelegramCommandHandler> handlers;
    private final TelegramMessageSender messageSender;

    /**
     * 입력된 Slash Command를 지원하는 Handler를 찾아 실행한다.
     */
    public void route(AbsSender sender, Long chatId, String text) {
        handlers.stream()
                .filter(handler -> handler.supports(text))
                .findFirst()
                .ifPresentOrElse(
                        handler -> handler.handle(sender, chatId, text),
                        () -> messageSender.sendMessage(
                                sender,
                                chatId,
                                text + " 은/는 지원하지 않는 명령어입니다.\n\n/help 를 입력하면 사용 가능한 명령어를 볼 수 있습니다."
                        )
                );
    }
}
