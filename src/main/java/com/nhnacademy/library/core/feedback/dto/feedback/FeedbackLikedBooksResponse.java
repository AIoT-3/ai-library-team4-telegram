package com.nhnacademy.library.core.feedback.dto.feedback;

import java.util.List;

public record FeedbackLikedBooksResponse(Long chatId, List<Long> bookIds) {
}
