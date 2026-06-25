package com.nhnacademy.library.core.book.service.search.strategy;

import com.nhnacademy.library.core.book.domain.SearchType;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackStats;
import com.nhnacademy.library.core.feedback.service.FeedbackService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * RAG 프롬프트에 전달할 도서 후보를 선별하는 검색 전략입니다.
 *
 * 하이브리드 검색으로 Retrieval 후보를 확보하고, RRF 임계값 필터링과 정렬을 거쳐
 * 상위 Rerank K개의 도서만 반환합니다.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RagSearchStrategy implements SearchStrategy {

    private static final int RETRIEVAL_K = 100; // 1차 후보
    private static final int RERANK_K = 5; // 최종 후보
    private static final double RRF_SCORE_THRESHOLD = 0.02; // RRF 점수
    private static final long MIN_FEEDBACK_COUNT = 5; // 피드백 최소 수
    private static final double MAX_FEEDBACK_BONUS = 0.005; // 피드백 가중치 -0.005 ~ +0.005

    private final FeedbackService feedbackService;
    private final HybridSearchStrategy hybridSearchStrategy;

    @Override
    public SearchType supports() {
        return SearchType.RAG;
    }

    /**
     * 하이브리드 검색 후보를 피드백 보정 점수와 RRF 임계값으로 추려 RAG Top-K를 만든다.
     */
    @Override
    public Page<BookSearchResponse> search(
            Pageable pageable,
            BookSearchRequest request
    ) {
        Page<BookSearchResponse> retrievalResult =
                hybridSearchStrategy.search(
                        PageRequest.of(0, RETRIEVAL_K),
                        request
                );
        // 후보 도서 ID 추출
        List<Long> bookIds = retrievalResult.getContent()
                .stream()
                .map(BookSearchResponse::getId)
                .toList();

        // 피드백 통계 일괄 조회
        Map<Long, FeedbackStats> feedbackStats = feedbackService.getBookFeedbackStats(bookIds);

        // 원본 RRF 점수에 제한된 피드백 보너스를 더한 점수로 정렬
        List<BookSearchResponse> rankedBooks = retrievalResult.getContent()
                .stream()
                .filter(book -> book.getRrfScore() != null)
                .sorted(Comparator.comparingDouble(
                        (BookSearchResponse book) -> calculateAdjustedScore(
                                book,
                                feedbackStats.getOrDefault(
                                        book.getId(),
                                        FeedbackStats.empty()
                                )
                        )
                ).reversed())
                .toList();

        List<BookSearchResponse> topBooks = rankedBooks.stream()
                .filter(book ->
                        book.getRrfScore() >= RRF_SCORE_THRESHOLD
                )
                .limit(RERANK_K)
                .toList();

        if (topBooks.isEmpty() && !rankedBooks.isEmpty()) {
            topBooks = rankedBooks.stream()
                    .limit(RERANK_K)
                    .toList();
            log.info(
                    "[RAG Top-K] 임계값 통과 결과가 없어 상위 {}권을 fallback으로 사용",
                    topBooks.size()
            );
        }

        log.info(
                "[RAG Top-K] Retrieval {}권 → Rerank {}권",
                retrievalResult.getNumberOfElements(),
                topBooks.size()
        );

        return new PageImpl<>(topBooks);
    }
    /**
     * 피드백이 최소 5건 이상이면 RRF 점수에 제한된 보너스를 반영한다.
     */
    private double calculateAdjustedScore(
            BookSearchResponse book,
            FeedbackStats feedback
    ) {
        double bonus = feedback.hasMinimumCount(MIN_FEEDBACK_COUNT)
                ? feedback.feedbackScore() * MAX_FEEDBACK_BONUS
                : 0.0;
        return book.getRrfScore() + bonus;
    }
}
