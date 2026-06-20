package com.nhnacademy.library.core.book.service.rag;

import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.book.util.TokenEstimator;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

@Slf4j
class RagContextKComparisonTest {

    private static final int[] K_VALUES = {3, 5, 10};
    private static final int MEASUREMENT_REPETITIONS = 1_000;

    @Test
    void comparesContextSizeEstimatedTokensAndBuildTimeByK() {
        List<BookSearchResponse> books = createBooks(10);
        Map<Integer, ContextMeasurement> measurements = new LinkedHashMap<>();

        for (int k : K_VALUES) {
            List<BookSearchResponse> candidates = books.subList(0, k);

            for (int i = 0; i < 100; i++) {
                RagContextBuilder.build(candidates);
            }

            long startedAt = System.nanoTime();
            String context = "";
            for (int i = 0; i < MEASUREMENT_REPETITIONS; i++) {
                context = RagContextBuilder.build(candidates);
            }
            long elapsedNanos = System.nanoTime() - startedAt;

            ContextMeasurement measurement = new ContextMeasurement(
                    context.length(),
                    TokenEstimator.estimate(context),
                    elapsedNanos / MEASUREMENT_REPETITIONS
            );
            measurements.put(k, measurement);

            log.info(
                    "[K 비교] K={}, characters={}, estimatedTokens={}, averageBuild={}ns",
                    k,
                    measurement.characters(),
                    measurement.estimatedTokens(),
                    measurement.averageBuildNanos()
            );
        }

        assertThat(measurements.get(3).estimatedTokens())
                .isLessThan(measurements.get(5).estimatedTokens());
        assertThat(measurements.get(5).estimatedTokens())
                .isLessThan(measurements.get(10).estimatedTokens());
        double tokenRatio =
                (double) measurements.get(5).estimatedTokens()
                        / measurements.get(10).estimatedTokens();
        assertThat(tokenRatio).isLessThan(0.6);
    }

    private List<BookSearchResponse> createBooks(int count) {
        String content = "자바와 스프링을 체계적으로 학습할 수 있는 실무 중심 도서입니다. "
                .repeat(10);

        return IntStream.rangeClosed(1, count)
                .mapToObj(index -> {
                    BookSearchResponse book = new BookSearchResponse(
                            (long) index,
                            "isbn-" + index,
                            "자바 실무 도서 " + index,
                            null,
                            "저자 " + index,
                            "출판사",
                            BigDecimal.valueOf(30_000),
                            null,
                            null,
                            content
                    );
                    book.updateSimilarity(0.99 - index * 0.01);
                    book.updateRrfScore(0.05 - index * 0.002);
                    return book;
                })
                .toList();
    }

    private record ContextMeasurement(
            int characters,
            int estimatedTokens,
            long averageBuildNanos
    ) {
    }
}
