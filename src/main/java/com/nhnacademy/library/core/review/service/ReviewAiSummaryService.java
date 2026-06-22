package com.nhnacademy.library.core.review.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * 리뷰 요약 조건 확인, AI 호출, 결과 저장의 전체 흐름을 조정합니다.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReviewAiSummaryService {

    private final ReviewSummaryStateService stateService;
    private final ReviewSummaryGenerator summaryGenerator;

    // 최소 리뷰 갯수
    @Value("${app.review.min-count-for-summary:5}")
    private int minimumReviewCount;

    /**
     * 조건을 만족하는 도서의 리뷰를 누적 요약합니다.
     *
     * @return 요약을 생성했으면 true, 조건 미충족이면 false
     */
    public boolean generateSummary(Long bookId) {
        // 요약할 데이터 준비
        Optional<ReviewSummaryPreparation> preparation =
                stateService.prepare(bookId, minimumReviewCount);
        // false: 요약 조건을 만족하지 않아 실행하지 않음
        if (preparation.isEmpty()) {
            log.debug("AI 리뷰 요약 조건 미충족: bookId={}", bookId);
            return false;
        }
        // true: AI 요약을 실제로 생성하고 저장
        try {
            String generatedSummary =
                    summaryGenerator.generate(preparation.get());
            stateService.complete(preparation.get(), generatedSummary);
            log.info("AI 리뷰 요약 생성 완료: bookId={}", bookId);
            return true;
        } catch (RuntimeException exception) {
            stateService.fail(bookId);
            throw exception;
        } // AI 호출이나 DB 저장 실패
    }
}
