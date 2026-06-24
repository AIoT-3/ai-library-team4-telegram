package com.nhnacademy.library.core.feedback.dto.feedback;

/**
 * GOOD/BAD 피드백의 집계 및 계산 결과입니다.
 */
public record FeedbackStats(
        long goodCount,
        long badCount,
        long totalCount,
        double goodRatio,
        double feedbackScore
) {

    public FeedbackStats {
        if (goodCount < 0 || badCount < 0) {
            throw new IllegalArgumentException(
                    "피드백 개수는 음수일 수 없습니다."
            );
        }
        if (totalCount != goodCount + badCount) {
            throw new IllegalArgumentException(
                    "전체 피드백 수가 GOOD/BAD 합계와 일치하지 않습니다."
            );
        }
        if (goodRatio < 0.0 || goodRatio > 1.0) {
            throw new IllegalArgumentException(
                    "긍정 비율은 0과 1 사이여야 합니다."
            );
        }
        if (feedbackScore < -1.0 || feedbackScore > 1.0) {
            throw new IllegalArgumentException(
                    "피드백 점수는 -1과 1 사이여야 합니다."
            );
        }
    }

    public static FeedbackStats from(long goodCount, long badCount) {
        if (goodCount < 0 || badCount < 0) {
            throw new IllegalArgumentException(
                    "피드백 개수는 음수일 수 없습니다."
            );
        }

        long totalCount = goodCount + badCount;
        if (totalCount == 0) {
            return empty();
        }

        return new FeedbackStats(
                goodCount,
                badCount,
                totalCount,
                (double) goodCount / totalCount,
                (double) (goodCount - badCount) / totalCount
        );
    }

    public static FeedbackStats from(BookFeedbackStatistics statistics) {
        if (statistics == null) {
            return empty();
        }
        return from(statistics.goodCount(), statistics.badCount());
    }

    public static FeedbackStats empty() {
        return new FeedbackStats(0, 0, 0, 0.0, 0.0);
    }
    // 전체 피드백 수가 가중치 반영에 필요한 최소 개수 이상인지 확인합니다.
    public boolean hasMinimumCount(long minimumCount) {
        if (minimumCount < 0) {
            throw new IllegalArgumentException(
                    "최소 피드백 수는 음수일 수 없습니다."
            );
        }
        return totalCount >= minimumCount;
    }
}
