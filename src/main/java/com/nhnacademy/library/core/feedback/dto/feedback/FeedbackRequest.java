package com.nhnacademy.library.core.feedback.dto.feedback;

import com.nhnacademy.library.core.feedback.domain.FeedbackType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Callbackd으로 전달된 도서 피드백 저장 요청입니다.
 * @Positive: 양수인지 검증
 */
public record FeedbackRequest(
        @NotNull
        @Positive
        Long userId,

        @NotNull
        @Positive
        Long searchSessionId,

        @NotNull
        @Positive
        Long bookId,

        @NotNull
        FeedbackType type
) {
}
