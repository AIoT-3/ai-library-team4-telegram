package com.nhnacademy.library.core.feedback.dto.search;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * 검색 세션 생성용 DTO
 * @param userId
 * @param query
 */
public record SearchSessionCreateRequest(
        @NotNull
        @Positive
        Long userId,

        @NotBlank
        @Size(max = 500)
        String query
) {
}
