package com.nhnacademy.library.core.feedback.dto.feedback;

import com.nhnacademy.library.core.feedback.domain.FeedbackType;
import com.nhnacademy.library.core.feedback.domain.SearchFeedback;

import java.time.OffsetDateTime;

/**
 * 피드백 조회 API와 Telegram 통계 명령에서 사용하는 응답 DTO입니다.
 */
public record FeedbackResponse(
        Long id,
        Long searchSessionId,
        Long userId,
        String query,
        Long bookId,
        String bookTitle,
        FeedbackType type,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {

    public static FeedbackResponse from(SearchFeedback feedback) {
        return new FeedbackResponse(
                feedback.getId(),
                feedback.getSearchSession().getId(),
                feedback.getSearchSession().getUserId(),
                feedback.getSearchSession().getQuery(),
                feedback.getBook().getId(),
                feedback.getBook().getTitle(),
                feedback.getType(),
                feedback.getCreatedAt(),
                feedback.getUpdatedAt()
        );
    }
}
