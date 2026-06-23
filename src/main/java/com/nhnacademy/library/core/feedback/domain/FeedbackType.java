package com.nhnacademy.library.core.feedback.domain;

/**
 * 사용자가 도서 추천 결과에 남길 수 있는 피드백 유형입니다.
 * 좋았음 / 별로였음
 */
public enum FeedbackType {
    GOOD(1),
    BAD(-1);

    private final int score;

    FeedbackType(int score) {
        this.score = score;
    }

    public int score() {
        return score;
    }
}
