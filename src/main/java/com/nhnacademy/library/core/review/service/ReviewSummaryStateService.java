package com.nhnacademy.library.core.review.service;

import com.nhnacademy.library.core.review.domain.BookReview;
import com.nhnacademy.library.core.review.domain.BookReviewSummary;
import com.nhnacademy.library.core.review.repository.BookReviewRepository;
import com.nhnacademy.library.core.review.repository.BookReviewSummaryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

/**
 * AI 호출 전후의 리뷰 요약 상태를 짧은 독립 트랜잭션으로 관리합니다.
 */
@Service
@RequiredArgsConstructor
public class ReviewSummaryStateService {

    private final BookReviewRepository reviewRepository;
    private final BookReviewSummaryRepository summaryRepository;

    /**
     * 요약 조건을 검사하고 이번 작업에 포함할 리뷰를 확정합니다.
     * prepare -> 요약 준비 및 생성 중 표시
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<ReviewSummaryPreparation> prepare(
            Long bookId,
            int minimumReviewCount
    ) {
        BookReviewSummary summary = summaryRepository
                .findForUpdateByBookId(bookId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "도서의 리뷰 통계 정보를 찾을 수 없습니다."
                ));
        // 리뷰 수가 최소 갯수 이상인지 확인
        if (!summary.hasEnoughReviews(minimumReviewCount)
                || !summary.needsSummary()) {
            return Optional.empty();
        }

        List<BookReview> reviews = summary.getLastSummarizedAt() == null
                ? reviewRepository.findAllByBookIdOrderByUpdatedAtAsc(bookId)
                : reviewRepository
                        .findAllByBookIdAndUpdatedAtAfterOrderByUpdatedAtAsc(
                                bookId,
                                summary.getLastSummarizedAt()
                        );

        if (reviews.isEmpty()) {
            return Optional.empty();
        }

        summary.startGenerating();

        OffsetDateTime summarizedThrough = reviews.getLast().getUpdatedAt();
        List<ReviewSummaryPreparation.ReviewText> reviewTexts = reviews.stream()
                .map(review -> new ReviewSummaryPreparation.ReviewText(
                        review.getRating(),
                        review.getContent()
                ))
                .toList();

        return Optional.of(new ReviewSummaryPreparation(
                bookId,
                summary.getBook().getTitle(),
                summary.getReviewSummary(),
                reviewTexts,
                summary.getReviewCount(),
                summarizedThrough
        ));
    }

    /**
     * 생성된 AI 요약과 요약 기준 시점을 저장합니다.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void complete(
            ReviewSummaryPreparation preparation,
            String generatedSummary
    ) {
        BookReviewSummary summary = summaryRepository
                .findForUpdateByBookId(preparation.bookId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "도서의 리뷰 통계 정보를 찾을 수 없습니다."
                ));

        summary.completeSummary(
                generatedSummary,
                preparation.summarizedThrough(),
                preparation.summarizedReviewCount()
        );
    }

    /**
     * AI 호출 실패 시 다음 요청에서 다시 요약할 수 있도록 상태를 복구합니다.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void fail(Long bookId) {
        summaryRepository.findForUpdateByBookId(bookId)
                .ifPresent(BookReviewSummary::failGenerating);
    }
}
