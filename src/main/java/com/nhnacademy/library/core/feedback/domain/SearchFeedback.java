package com.nhnacademy.library.core.feedback.domain;

import com.nhnacademy.library.core.book.domain.Book;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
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
 * 한 검색 결과에 포함된 특정 도서에 사용자가 남긴 피드백입니다.
 * @UniqueConstraint: 중복 방지(같은 도서에 피드백 행을 두개 이상 생성 X)
 * @Index: 조회 속도 높이는 용도
 *  - uk: unique key
 *  - idx: index
 *  - fk: foreign key
 *  - chk: check constraint
 */
@Entity
@Table(
        name = "book_search_feedback",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_book_search_feedback_session_book",
                        columnNames = {"search_session_id", "book_id"}
                )
        },
        indexes = {
                @Index(
                        name = "idx_book_search_feedback_book_type",
                        columnList = "book_id, type"
                ),
                @Index(
                        name = "idx_book_search_feedback_created_at",
                        columnList = "created_at"
                )
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SearchFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "search_session_id", nullable = false)
    private BookSearchSession searchSession;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "book_id", nullable = false)
    private Book book;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20)
    private FeedbackType type;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    private SearchFeedback(
            BookSearchSession searchSession,
            Book book,
            FeedbackType type
    ) {
        validate(searchSession, book, type);
        this.searchSession = searchSession;
        this.book = book;
        this.type = type;
    }

    public static SearchFeedback create(
            BookSearchSession searchSession,
            Book book,
            FeedbackType type
    ) {
        return new SearchFeedback(searchSession, book, type);
    }

    public void updateType(FeedbackType type) {
        if (type == null) {
            throw new IllegalArgumentException("피드백 유형은 필수입니다.");
        }
        this.type = type;
    }

    @PrePersist
    void onCreate() {
        OffsetDateTime now = OffsetDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = OffsetDateTime.now();
    }

    private static void validate(
            BookSearchSession searchSession,
            Book book,
            FeedbackType type
    ) {
        if (searchSession == null) {
            throw new IllegalArgumentException("검색 세션은 필수입니다.");
        }
        if (book == null) {
            throw new IllegalArgumentException("피드백 대상 도서는 필수입니다.");
        }
        if (type == null) {
            throw new IllegalArgumentException("피드백 유형은 필수입니다.");
        }
    }
}
