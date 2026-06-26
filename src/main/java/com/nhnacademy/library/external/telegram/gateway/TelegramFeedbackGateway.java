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

    /**
     * Telegram 검색 1회를 피드백 연결용 검색 세션으로 생성한다.
     */
    Long createSearchSession(Long chatId, String query);

    /**
     * Telegram 피드백 Callback에서 변환된 GOOD/BAD 피드백을 저장한다.
     */
    Long recordFeedback(FeedbackRequest request);

    /**
     * Telegram 사용자 기준 피드백 목록을 조회한다.
     */
    List<FeedbackResponse> getUserFeedback(Long chatId);

    /**
     * 검색어 기준 GOOD/BAD 피드백 통계를 조회한다.
     */
    FeedbackStats getQueryFeedbackStats(String query);

    /**
     * 개인화 RAG와 /preference 명령에서 사용할 사용자 피드백 프로필을 조회한다.
     */
    UserFeedbackProfile getUserFeedbackProfile(Long chatId);
}
