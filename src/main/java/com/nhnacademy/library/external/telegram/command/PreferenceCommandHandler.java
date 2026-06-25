package com.nhnacademy.library.external.telegram.command;

import com.nhnacademy.library.core.feedback.dto.feedback.UserFeedbackProfile;
import com.nhnacademy.library.external.telegram.formatter.TelegramFeedbackFormatter;
import com.nhnacademy.library.external.telegram.gateway.TelegramFeedbackGateway;
import com.nhnacademy.library.external.telegram.sender.TelegramMessageSender;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.meta.bots.AbsSender;

/**
 * 개인 선호도 명령어 추가
 * /preference
 */
@Component
@RequiredArgsConstructor
public class PreferenceCommandHandler implements TelegramCommandHandler {

    private final TelegramFeedbackGateway gateway;
    private final TelegramFeedbackFormatter feedbackFormatter;
    private final TelegramMessageSender messageSender;

    /**
     * /preference 명령어만 처리한다.
     */
    @Override
    public boolean supports(String text) {
        return "/preference".equals(text);
    }

    /**
     * GOOD/BAD 피드백 기반 사용자 선호 요약을 조회해 전송한다.
     */
    @Override
    public void handle(AbsSender sender, Long chatId, String text) {
        Long userId = chatId;

        UserFeedbackProfile profile = gateway.getUserFeedbackProfile(userId);

        messageSender.sendMessage(
                sender,
                chatId,
                feedbackFormatter.formatUserPreference(profile)
        );
    }
}
