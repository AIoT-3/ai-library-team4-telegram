package com.nhnacademy.library.core.review.dto;

import java.time.OffsetDateTime;

/**
 * 특정 도서에 작성된 리뷰의 집계 결과를 전달하는 DTO입니다.
 *
 * <p>JPQL 집계 함수의 반환 타입에 맞춰 COUNT와 SUM은 {@link Long},
 * AVG는 {@link Double}로 받습니다.</p>
 */
public record ReviewStatisticsDto(
        Long reviewCount,
        Double averageRating,
        Long rating1Count,
        Long rating2Count,
        Long rating3Count,
        Long rating4Count,
        Long rating5Count,
        OffsetDateTime lastReviewedAt
) {
}
