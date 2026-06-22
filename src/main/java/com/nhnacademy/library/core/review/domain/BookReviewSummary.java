package com.nhnacademy.library.core.review.domain;

import com.nhnacademy.library.core.book.domain.Book;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Entity
@Table(
        name = "book_review_summary",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_book_review_summary_book",
                columnNames = "book_id"
        )
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookReviewSummary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(name = "review_count", nullable = false)
    private long reviewCount;

    @Column(name = "average_rating", precision = 3, scale = 2)
    private BigDecimal averageRating;

    @Column(name = "rating_1_count", nullable = false)
    private long rating1Count;

    @Column(name = "rating_2_count", nullable = false)
    private long rating2Count;

    @Column(name = "rating_3_count", nullable = false)
    private long rating3Count;

    @Column(name = "rating_4_count", nullable = false)
    private long rating4Count;

    @Column(name = "rating_5_count", nullable = false)
    private long rating5Count;

    @Column(name = "review_summary", columnDefinition = "TEXT")
    private String reviewSummary;

    @Column(name = "last_summarized_count", nullable = false)
    private long lastSummarizedCount;

    @Column(name = "summary_dirty", nullable = false)
    private boolean summaryDirty;

    @Column(name = "generating", nullable = false)
    private boolean generating;

    @Column(name = "last_reviewed_at")
    private OffsetDateTime lastReviewedAt;

    @Column(name = "last_summarized_at")
    private OffsetDateTime lastSummarizedAt;

    @Version
    private long version;

    private BookReviewSummary(Book book) {
        if (book == null) {
            throw new IllegalArgumentException("도서는 필수입니다.");
        }

        this.book = book;
        this.summaryDirty = true;
    }

    public static BookReviewSummary create(Book book) {
        return new BookReviewSummary(book);
    }

    public void updateStatistics(
            long reviewCount,
            BigDecimal averageRating,
            long rating1Count,
            long rating2Count,
            long rating3Count,
            long rating4Count,
            long rating5Count,
            OffsetDateTime lastReviewedAt
    ) {
        this.reviewCount = reviewCount;
        this.averageRating = averageRating;
        this.rating1Count = rating1Count;
        this.rating2Count = rating2Count;
        this.rating3Count = rating3Count;
        this.rating4Count = rating4Count;
        this.rating5Count = rating5Count;
        this.lastReviewedAt = lastReviewedAt;
        this.summaryDirty = true;
    }

    public void startGenerating() {
        if (generating) {
            throw new IllegalStateException("이미 리뷰 요약을 생성 중입니다.");
        }

        this.generating = true;
    }

    public void completeSummary(
            String reviewSummary,
            OffsetDateTime summarizedThrough,
            long summarizedReviewCount
    ) {
        if (reviewSummary == null || reviewSummary.isBlank()) {
            throw new IllegalArgumentException("리뷰 요약은 비어 있을 수 없습니다.");
        }

        this.reviewSummary = reviewSummary.trim();
        this.lastSummarizedCount = summarizedReviewCount;
        this.lastSummarizedAt = summarizedThrough;
        this.summaryDirty = reviewCount > summarizedReviewCount;
        this.generating = false;
    }

    public void failGenerating() {
        this.generating = false;
        this.summaryDirty = true;
    }

    public boolean hasEnoughReviews(int minimumReviewCount) {
        return reviewCount >= minimumReviewCount;
    }

    public boolean needsSummary() {
        return summaryDirty && !generating;
    }
}
