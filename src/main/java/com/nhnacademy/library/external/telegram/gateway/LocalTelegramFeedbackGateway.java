package com.nhnacademy.library.external.telegram.gateway;

import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackRequest;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackResponse;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackStats;
import com.nhnacademy.library.core.feedback.dto.feedback.UserFeedbackProfile;
import com.nhnacademy.library.core.feedback.service.FeedbackService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 현재 애플리케이션 내부 FeedbackService로 위임하는 기본 Gateway 구현체입니다.
 */
@Component
@RequiredArgsConstructor
public class LocalTelegramFeedbackGateway implements TelegramFeedbackGateway {

    private final FeedbackService feedbackService;

    @Override
    public Long createSearchSession(Long chatId, String query) {
        return feedbackService.createSearchSession(chatId, query);
    }

    @Override
    public Long recordFeedback(FeedbackRequest request) {
        return feedbackService.recordFeedback(request);
    }

    @Override
    public List<FeedbackResponse> getUserFeedback(Long chatId) {
        return feedbackService.getUserFeedback(chatId);
    }

    @Override
    public FeedbackStats getQueryFeedbackStats(String query) {
        return feedbackService.getQueryFeedbackStats(query);
    }

    @Override
    public UserFeedbackProfile getUserFeedbackProfile(Long chatId) {
        return feedbackService.getUserFeedbackProfile(chatId);
    }
}
