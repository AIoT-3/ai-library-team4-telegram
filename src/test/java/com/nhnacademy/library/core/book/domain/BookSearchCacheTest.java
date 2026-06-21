package com.nhnacademy.library.core.book.domain;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;

class BookSearchCacheTest {

    @Test
    void recordsAccessTimeAndCount() {
        OffsetDateTime createdAt =
                OffsetDateTime.parse("2026-06-21T00:00:00Z");
        OffsetDateTime accessedAt = createdAt.plusMinutes(10);
        BookSearchCache cache = BookSearchCache.create(
                "자바 책 추천",
                new float[]{1.0f, 2.0f},
                "[]",
                createdAt,
                1800
        );

        cache.recordAccess(accessedAt);

        assertThat(cache.getAccessCount()).isEqualTo(1);
        assertThat(cache.getLastAccessedAt()).isEqualTo(accessedAt);
    }

    @Test
    void embeddingIsDefensivelyCopied() {
        float[] embedding = {1.0f, 2.0f};
        BookSearchCache cache = BookSearchCache.create(
                "자바 책 추천",
                embedding,
                "[]",
                OffsetDateTime.parse("2026-06-21T00:00:00Z"),
                1800
        );

        embedding[0] = 99.0f;
        float[] retrieved = cache.getQueryEmbedding();
        retrieved[1] = 99.0f;

        assertThat(cache.getQueryEmbedding())
                .containsExactly(1.0f, 2.0f);
    }
}
