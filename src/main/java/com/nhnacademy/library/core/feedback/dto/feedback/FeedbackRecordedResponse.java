package com.nhnacademy.library.core.feedback.dto.feedback;

/**
 * 피드백 저장 응답 DTO입니다.
 *
 * @param feedbackId 저장되었거나 갱신된 피드백 ID
 */
public record FeedbackRecordedResponse(
        Long feedbackId
) {
}
