package com.nhnacademy.library.core.review.repository;

import com.nhnacademy.library.core.review.domain.BookReview;
import com.nhnacademy.library.core.review.dto.ReviewStatisticsDto;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public interface BookReviewRepository extends JpaRepository<BookReview, Long> {
    // 특정 도서의 리뷰 목록
    Page<BookReview> findAllByBookId(
            Long bookId,
            Pageable pageable
    );
    // 사용자의 기존 리뷰 조회
    Optional<BookReview> findByBookIdAndReviewerId(
            Long bookId,
            String reviewerId
    );
    // 중복 작성 확인
    boolean existsByBookIdAndReviewerId(
            Long bookId,
            String reviewerId
    );
    // 리뷰 갯수 조회
    long countByBookId(Long bookId);

    /**
     * 최초 요약에 사용할 도서의 전체 리뷰를 조회합니다.
     */
    List<BookReview> findAllByBookIdOrderByUpdatedAtAsc(Long bookId);

    /**
     * 마지막 요약 이후 생성되거나 수정된 리뷰만 조회합니다.
     */
    List<BookReview> findAllByBookIdAndUpdatedAtAfterOrderByUpdatedAtAsc(
            Long bookId,
            OffsetDateTime lastSummarizedAt
    );

    @Query("""
          SELECT new com.nhnacademy.library.core.review.dto.ReviewStatisticsDto(
              COUNT(r),
              AVG(r.rating),
              SUM(CASE WHEN r.rating = 1 THEN 1 ELSE 0 END),
              SUM(CASE WHEN r.rating = 2 THEN 1 ELSE 0 END),
              SUM(CASE WHEN r.rating = 3 THEN 1 ELSE 0 END),
              SUM(CASE WHEN r.rating = 4 THEN 1 ELSE 0 END),
              SUM(CASE WHEN r.rating = 5 THEN 1 ELSE 0 END),
              MAX(r.updatedAt)
          )
          FROM BookReview r
          WHERE r.book.id = :bookId
          """)
    ReviewStatisticsDto calculateStatisticsByBookId(
            @Param("bookId") Long bookId
    );
}
