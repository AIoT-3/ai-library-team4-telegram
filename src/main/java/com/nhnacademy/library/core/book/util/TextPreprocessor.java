package com.nhnacademy.library.core.book.util;

import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;

public final class TextPreprocessor {

    private static final String HTML_TAG_PATTERN = "<[^>]*>";
    // 한글만 아니라 중국어, 일본어, 키릴 문자 등 모든 Unicode 문자를 유지한다.
    private static final String SPECIAL_CHAR_PATTERN = "[^\\p{L}\\p{N}\\s]";
    private static final String SPACE_PATTERN = "\\s+";

    private TextPreprocessor() {
    }

    public static String preprocess(String text) {
        if (!StringUtils.hasText(text)) {
            return "";
        }

        String decoded = HtmlUtils.htmlUnescape(text);
        String cleaned = decoded.replaceAll(HTML_TAG_PATTERN, "");
        cleaned = cleaned.replaceAll(SPECIAL_CHAR_PATTERN, "");
        cleaned = cleaned.replaceAll(SPACE_PATTERN, " ");

        return cleaned.trim().toLowerCase();
    }
}
