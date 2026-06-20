package com.nhnacademy.library.core.book.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class VectorSimilarityTest {

    @Test
    void sameDirectionHasSimilarityOne() {
        double similarity = VectorSimilarity.cosine(
                new float[]{1.0f, 2.0f, 3.0f},
                new float[]{2.0f, 4.0f, 6.0f}
        );

        assertThat(similarity).isCloseTo(1.0, within(0.000001));
    }

    @Test
    void perpendicularVectorsHaveSimilarityZero() {
        double similarity = VectorSimilarity.cosine(
                new float[]{1.0f, 0.0f},
                new float[]{0.0f, 1.0f}
        );

        assertThat(similarity).isZero();
    }

    private static org.assertj.core.data.Offset<Double> within(double value) {
        return org.assertj.core.data.Offset.offset(value);
    }
}
