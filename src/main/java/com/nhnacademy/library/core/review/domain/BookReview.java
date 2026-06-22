package com.nhnacademy.library.core.review.domain;

import com.nhnacademy.library.core.book.domain.Book;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 사용자가 도서에 작성한 평점과 리뷰 내용을 저장하는 엔티티입니다.
 *
 * 리뷰 원문은 이후 평균 평점 계산, 리뷰 통계 집계, AI 리뷰 요약 생성의
 * 입력 데이터로 사용됩니다.
 */
@Entity
@Table(
        name = "book_review",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_book_review_book_reviewer",
                        columnNames = {"book_id", "reviewer_id"}
                )
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Column(name = "reviewer_id", nullable = false, length = 100)
    private String reviewerId;

    @Column(name = "rating", nullable = false)
    private int rating;

    @Column(name = "content", nullable = false, length = 2000)
    private String content;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    private BookReview(
            Book book,
            String reviewerId,
            int rating,
            String content
    ) {
        validate(book, reviewerId, rating, content);

        this.book = book;
        this.reviewerId = reviewerId.trim();
        this.rating = rating;
        this.content = content.trim();
    }

    public static BookReview create(
            Book book,
            String reviewerId,
            int rating,
            String content
    ) {
        return new BookReview(book, reviewerId, rating, content);
    }

    public void update(int rating, String content) {
        validateRating(rating);
        validateContent(content);

        this.rating = rating;
        this.content = content.trim();
    }
    // 최초 생성 시간
    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }
    // 리뷰 수정 시 updatedAt을 갱신
    @PreUpdate
    void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }

    private static void validate(
            Book book,
            String reviewerId,
            int rating,
            String content
    ) {
        if (book == null) {
            throw new IllegalArgumentException("리뷰 대상 도서는 필수입니다.");
        }
        if (reviewerId == null || reviewerId.isBlank()) {
            throw new IllegalArgumentException("리뷰 작성자 식별값은 필수입니다.");
        }
        validateRating(rating);
        validateContent(content);
    }

    private static void validateRating(int rating) {
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException(
                    "평점은 1점에서 5점 사이여야 합니다."
            );
        }
    }

    private static void validateContent(String content) {
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("리뷰 내용은 필수입니다.");
        }
        if (content.trim().length() > 2000) {
            throw new IllegalArgumentException(
                    "리뷰 내용은 2000자를 초과할 수 없습니다."
            );
        }
    }
}
