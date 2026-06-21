package com.nhnacademy.library.core.book.util;

/**
 * 두 임베딩 벡터의 코사인 유사도를 계산하는 벡터 연산 유틸
 */
public final class VectorSimilarity {

    private VectorSimilarity() {
    }

    public static double cosine(float[] left, float[] right) {
        if (left == null || right == null) {
            throw new IllegalArgumentException("비교할 벡터는 null일 수 없습니다.");
        }
        // 벡터 길이 검증
        if (left.length != right.length || left.length == 0) {
            return 0.0;
        }
        // 값 초기화
        double dotProduct = 0.0; // 두 벡터의 내적
        double leftMagnitude = 0.0; // 왼쪽 벡터 크기의 제곱
        double rightMagnitude = 0.0; // 오른쪽 벡터 크기의 제곱
        // 내적과 벡터 크기 계산
        for (int i = 0; i < left.length; i++) {
            dotProduct += left[i] * right[i];
            leftMagnitude += left[i] * left[i];
            rightMagnitude += right[i] * right[i];
        }
        // 영 벡터 방어
        if (leftMagnitude == 0.0 || rightMagnitude == 0.0) {
            return 0.0;
        }
        // 코사인 유사도 계산
        return dotProduct /
                (Math.sqrt(leftMagnitude) * Math.sqrt(rightMagnitude));
    }
}
