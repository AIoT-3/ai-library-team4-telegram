package com.nhnacademy.library.core.feedback.dto.feedback;

import java.util.List;

public record UserFeedbackProfile(
        Long userId,
        List<String> likedQueries,
        List<String> dislikedQueries,
        List<String> likedBookTitles,
        List<String> dislikedBookTitles
) {

    public boolean isEmpty() {
        return likedQueries.isEmpty()
                && dislikedQueries.isEmpty()
                && likedBookTitles.isEmpty()
                && dislikedBookTitles.isEmpty();
    }
}