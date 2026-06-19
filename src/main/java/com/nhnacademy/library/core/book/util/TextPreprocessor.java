package com.nhnacademy.library.core.book.util;

import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;


public class TextPreprocessor {
    private static final String HTML_TAG_PATTERN = "<[^>]*>";
    private static final String SPECIAL_CHAR_PATTERN = "[^가-힣a-zA-Z0-9\\s]";
    private static final String SPACE_PATTERN = "\\s+";

    public static String preprocess(String text) {
        if (!StringUtils.hasText(text)) {
            return "";
        }
        // html entity decoding
        String decoded = HtmlUtils.htmlUnescape(text);
        String cleaned = decoded.replaceAll(HTML_TAG_PATTERN, "");
        cleaned = cleaned.replaceAll(SPECIAL_CHAR_PATTERN, "");
        cleaned = cleaned.replaceAll(SPACE_PATTERN, " ");

        return cleaned.trim().toLowerCase();
    }
}
