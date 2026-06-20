package com.nhnacademy.library.core.book.util;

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
