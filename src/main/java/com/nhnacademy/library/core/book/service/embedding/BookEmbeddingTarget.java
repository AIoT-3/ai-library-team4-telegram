package com.nhnacademy.library.core.book.service.embedding;

public record BookEmbeddingTarget(
        Long bookId,
        String title,
        String authorName,
        String bookContent
) {
}