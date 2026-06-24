package com.nhnacademy.library.external.telegram.gateway;

import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackRequest;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackResponse;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackStats;
import com.nhnacademy.library.core.feedback.dto.feedback.UserFeedbackProfile;

import java.util.List;

/**
 * Telegram 어댑터가 피드백 기능을 호출하기 위한 포트입니다.
 */
public interface TelegramFeedbackGateway {

    Long createSearchSession(Long userId, String query);

    Long recordFeedback(FeedbackRequest request);

    List<FeedbackResponse> getUserFeedback(Long userId);

    FeedbackStats getQueryFeedbackStats(String query);

    UserFeedbackProfile getUserFeedbackProfile(Long userId);
}
