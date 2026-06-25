package com.nhnacademy.library.external.telegram.command;

import com.nhnacademy.library.external.telegram.sender.TelegramMessageSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.bots.AbsSender;

@Component
@RequiredArgsConstructor
public class HelpCommandHandler implements TelegramCommandHandler {
    private final TelegramMessageSender messageSender;

    /**
     * /help 명령어만 처리한다.
     */
    @Override
    public boolean supports(String text) {
        return "/help".equals(text);
    }

    /**
     * 사용 가능한 Telegram 명령어와 자연어 검색 사용법을 안내한다.
     */
    @Override
    public void handle(AbsSender sender, Long chatId, String text) {
        messageSender.sendMessage(
                sender,
                chatId,
                """
                    AI 도서관 봇 명령어
                    
                    [봇 제어]
                    /start - 시작 안내

                    [도서 검색]
                    일반 문장을 입력하면 AI가 도서를 추천합니다.
                    예) 스프링 입문서 추천해줘

                    [피드백]
                    /stats 검색어 - 검색어별 피드백 통계
                    /mystats - 내가 남긴 피드백 목록

                    [개인화]
                    /preference - 내 피드백 기반 선호 요약
                    """
                );
    }

}
