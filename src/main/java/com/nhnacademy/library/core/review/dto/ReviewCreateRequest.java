package com.nhnacademy.library.core.review.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record ReviewCreateRequest(
        @NotNull
        @Positive
        Long bookId,

        @NotBlank
        @Size(max = 100)
        String reviewerId,

        @Min(1)
        @Max(5)
        int rating,

        @NotBlank
        @Size(max = 2000)
        String content
) {
}
