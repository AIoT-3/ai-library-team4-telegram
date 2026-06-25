package com.nhnacademy.library.core.book.util;

import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class IsbnNormalizer {

    private static final Pattern ISBN_10_PATTERN = Pattern.compile(
            "(?<!\\d)(\\d{9}[\\dXx])(?!\\d)"
    );

    private IsbnNormalizer() {
    }

    public static String extractValidIsbn10(String rawValue) {
        if (!StringUtils.hasText(rawValue)) {
            return null;
        }

        Matcher matcher = ISBN_10_PATTERN.matcher(rawValue.trim());
        if (!matcher.find()) {
            return null;
        }

        String candidate = matcher.group(1).toUpperCase(Locale.ROOT);
        return hasValidChecksum(candidate) ? candidate : null;
    }

    private static boolean hasValidChecksum(String isbn10) {
        int sum = 0;

        for (int index = 0; index < 10; index++) {
            char character = isbn10.charAt(index);
            int value = character == 'X' ? 10 : character - '0';
            int weight = 10 - index;
            sum += value * weight;
        }

        return sum % 11 == 0;
    }
}
