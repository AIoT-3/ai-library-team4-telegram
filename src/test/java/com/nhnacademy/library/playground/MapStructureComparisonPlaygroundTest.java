package com.nhnacademy.library.playground;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * HashMap과 TreeMap의 차이를 RRF 점수 누적 상황으로 비교하는 실습 테스트입니다.
 */
class MapStructureComparisonPlaygroundTest {

    private static final int BOOK_COUNT = 160_000;
    private static final int HIT_COUNT = 500_000;
    private static final int RRF_K = 60;

    @Test
    @DisplayName("HashMap과 TreeMap의 점수 누적/조회/정렬 비용을 비교한다")
    void compareHashMapAndTreeMapForRrfScoreAccumulation() {
        List<Long> rankedBookIds = generateRankedBookIds();

        Measurement hashMapMeasurement = measure("HashMap", new HashMap<>(), rankedBookIds);
        Measurement treeMapMeasurement = measure("TreeMap", new TreeMap<>(), rankedBookIds);

        System.out.println();
        System.out.println("==== Map Structure Comparison ====");
        print(hashMapMeasurement);
        print(treeMapMeasurement);

        assertThat(hashMapMeasurement.uniqueBookCount()).isEqualTo(treeMapMeasurement.uniqueBookCount());
        assertThat(hashMapMeasurement.top10()).hasSize(10);
        assertThat(treeMapMeasurement.top10()).hasSize(10);
    }

    private Measurement measure(String name, Map<Long, Double> scores, List<Long> rankedBookIds) {
        long accumulationStart = System.nanoTime();

        for (int i = 0; i < rankedBookIds.size(); i++) {
            Long bookId = rankedBookIds.get(i);
            int rank = (i % 100) + 1;
            double rrfScore = 1.0 / (RRF_K + rank);

            scores.merge(bookId, rrfScore, Double::sum);
        }

        long accumulationMs = elapsedMs(accumulationStart);

        long lookupStart = System.nanoTime();
        double lookupSum = 0.0;
        for (Long bookId : rankedBookIds) {
            lookupSum += scores.getOrDefault(bookId, 0.0);
        }
        long lookupMs = elapsedMs(lookupStart);

        long finalSortStart = System.nanoTime();
        List<Map.Entry<Long, Double>> top10 = scores.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(10)
                .toList();
        long finalSortMs = elapsedMs(finalSortStart);

        return new Measurement(
                name,
                scores.size(),
                accumulationMs,
                lookupMs,
                finalSortMs,
                lookupSum,
                top10
        );
    }

    private List<Long> generateRankedBookIds() {
        Random random = new Random(42);
        List<Long> ids = new ArrayList<>(HIT_COUNT);

        for (int i = 0; i < HIT_COUNT; i++) {
            ids.add((long) random.nextInt(BOOK_COUNT) + 1);
        }

        return ids;
    }

    private void print(Measurement measurement) {
        System.out.printf(
                "%s: uniqueBooks=%,d%n",
                measurement.name(),
                measurement.uniqueBookCount()
        );
        System.out.printf(
                "  accumulate = %dms (%.3fs)%n",
                measurement.accumulationMs(),
                measurement.accumulationMs() / 1000.0
        );
        System.out.printf(
                "  lookup     = %dms (%.3fs)%n",
                measurement.lookupMs(),
                measurement.lookupMs() / 1000.0
        );
        System.out.printf(
                "  finalSort  = %dms (%.3fs)%n",
                measurement.finalSortMs(),
                measurement.finalSortMs() / 1000.0
        );
        System.out.printf(
                "  total      = %dms (%.3fs)%n",
                measurement.totalMs(),
                measurement.totalMs() / 1000.0
        );
        System.out.printf(
                "  lookupSum  = %.4f%n",
                measurement.lookupSum()
        );

        System.out.println("  top10 by score:");
        for (int i = 0; i < measurement.top10().size(); i++) {
            Map.Entry<Long, Double> entry = measurement.top10().get(i);
            System.out.printf("  %2d. bookId=%d, score=%.6f%n", i + 1, entry.getKey(), entry.getValue());
        }
    }

    private long elapsedMs(long startNanos) {
        return (System.nanoTime() - startNanos) / 1_000_000;
    }

    private record Measurement(
            String name,
            int uniqueBookCount,
            long accumulationMs,
            long lookupMs,
            long finalSortMs,
            double lookupSum,
            List<Map.Entry<Long, Double>> top10
    ) {
        long totalMs() {
            return accumulationMs + lookupMs + finalSortMs;
        }
    }
}
