package com.nhnacademy.library.core.book.util;

/**
 * 프롬프트 문자열 길이를 바탕으로 입력 토큰 수를 대략 추정하는 유틸
 */
public final class TokenEstimator {

    private static final int APPROXIMATE_CHARACTERS_PER_TOKEN = 2;

    private TokenEstimator() {
    }

    public static int estimate(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }

        return (text.length() + APPROXIMATE_CHARACTERS_PER_TOKEN - 1)
                / APPROXIMATE_CHARACTERS_PER_TOKEN;
    }
}
