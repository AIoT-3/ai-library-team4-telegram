package com.nhnacademy.library.external.telegram.command;

import com.nhnacademy.library.external.telegram.sender.TelegramMessageSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.bots.AbsSender;

@Component
@RequiredArgsConstructor
public class HelpCommandHandler implements TelegramCommandHandler {
    private final TelegramMessageSender messageSender;

    @Override
    public boolean supports(String text) {
        return "/help".equals(text);
    }

    @Override
    public void handle(AbsSender sender, Long chatId, String text) {
        messageSender.sendMessage(
                sender,
                chatId,
                """
                     ▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬
                     AI 도서관 봇 명령어 안내
                     ▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬
                     [도서 검색]
                     ❗️명령어가 아닌 일반 문장을 입력하면 도서를 추천합니다.
                     ▶ 예: 스프링 입문서 추천해줘
                     
                     [봇 제어]
                     /start
                     ▶ 봇을 시작하고 기본 안내를 확인합니다.
                     
                     [도움말]
                     /help
                     ▶ 사용할 수 있는 명령어 목록을 확인합니다.
                     
                     [피드백 통계]
                     /stats 검색어
                     ▶ 특정 검색어에 대한 피드백 통계를 확인합니다.
                     ▶ 예: /stats 스프링
                     /mystats
                     ▶ 내가 남긴 도서 피드백 목록을 확인합니다.
                     
                     [개인화]
                     /preference
                     ▶ 내가 남긴 피드백을 기반으로 개인 선호 요약을 확인합니다.
                     """
                );
    }

}
