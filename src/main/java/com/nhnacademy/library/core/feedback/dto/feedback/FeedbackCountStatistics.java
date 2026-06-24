package com.nhnacademy.library.core.feedback.dto.feedback;

/**
 * 특정 조건에 해당하는 GOOD/BAD 개수 집계 결과입니다.
 */
public record FeedbackCountStatistics(
        long goodCount,
        long badCount
) {
}
