package com.nhnacademy.library.core.review.repository;

import com.nhnacademy.library.core.review.domain.BookReviewSummary;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BookReviewSummaryRepository extends JpaRepository<BookReviewSummary, Long> {
    Optional<BookReviewSummary> findByBookId(Long bookId);
    boolean existsByBookId(Long bookId);

    /**
     * 동일 도서의 요약 작업이 중복으로 시작되지 않도록 행 잠금과 함께 조회합니다.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT s
            FROM BookReviewSummary s
            JOIN FETCH s.book
            WHERE s.book.id = :bookId
            """)
    Optional<BookReviewSummary> findForUpdateByBookId(
            @Param("bookId") Long bookId
    );
}
