package com.nhnacademy.library.core.feedback.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 사용자가 실행한 한 번의 도서 추천 검색을 나타냅니다.
 *
 * 생성된 ID는 피드백 Callback 데이터에서 검색어를 복원하는 식별자로 사용됩니다.
 */
@Entity
@Table(
        name = "book_search_session",
        indexes = {
                @Index(
                        name = "idx_book_search_session_user_created_at",
                        columnList = "user_id, created_at"
                )
        }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BookSearchSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "query", nullable = false, length = 500)
    private String query;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    private BookSearchSession(Long userId, String query) {
        validate(userId, query);
        this.userId = userId;
        this.query = query.trim();
    }

    public static BookSearchSession create(Long userId, String query) {
        return new BookSearchSession(userId, query);
    }

    @PrePersist
    void onCreate() {
        this.createdAt = OffsetDateTime.now();
    }

    private static void validate(Long userId, String query) {
        if (userId == null) {
            throw new IllegalArgumentException("사용자 ID는 필수입니다.");
        }
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException("검색어는 필수입니다.");
        }
        if (query.trim().length() > 500) {
            throw new IllegalArgumentException(
                    "검색어는 500자를 초과할 수 없습니다."
            );
        }
    }
}
