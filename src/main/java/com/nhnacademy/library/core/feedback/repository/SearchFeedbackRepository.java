package com.nhnacademy.library.core.feedback.repository;

import com.nhnacademy.library.core.feedback.domain.FeedbackType;
import com.nhnacademy.library.core.feedback.domain.SearchFeedback;
import com.nhnacademy.library.core.feedback.dto.feedback.BookFeedbackStatistics;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackCountStatistics;
import jakarta.persistence.FetchType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
/**
 * 검색 결과에 대한 사용자 피드백의 저장, 조회 및 통계 집계를 담당하는 Repository입니다.
 */
public interface SearchFeedbackRepository
        extends JpaRepository<SearchFeedback, Long> {

    Optional<SearchFeedback> findBySearchSessionIdAndBookId(
            Long searchSessionId,
            Long bookId
    );

    @EntityGraph(attributePaths = "searchSession")
    List<SearchFeedback> findBySearchSessionUserIdOrderByCreatedAtDesc(
            Long userId
    );

    List<SearchFeedback> findByBookId(Long bookId);

    List<SearchFeedback> findByTypeAndCreatedAtAfter(
            FeedbackType type,
            OffsetDateTime createdAfter
    );

    @EntityGraph(attributePaths = "searchSession")
    List<SearchFeedback> findByCreatedAtAfterOrderByCreatedAtDesc(
            OffsetDateTime createdAfter
    );
    // GOOD 누르면 1 더하고 아니면 0
    @Query("""
            SELECT new com.nhnacademy.library.core.feedback.dto.feedback.BookFeedbackStatistics(
                f.bookId,
                SUM(CASE WHEN f.type = com.nhnacademy.library.core.feedback.domain.FeedbackType.GOOD
                         THEN 1 ELSE 0 END),
                SUM(CASE WHEN f.type = com.nhnacademy.library.core.feedback.domain.FeedbackType.BAD
                         THEN 1 ELSE 0 END)
            )
            FROM SearchFeedback f
            WHERE f.bookId IN :bookIds
            GROUP BY f.bookId
            """)
    List<BookFeedbackStatistics> calculateStatisticsByBookIds(
            @Param("bookIds") List<Long> bookIds
    );
    // 특정 검색어에서 특정 도서에 남겨진 GOOD/BAD 피드백을 집계합니다.
    @Query("""
            SELECT new com.nhnacademy.library.core.feedback.dto.feedback.BookFeedbackStatistics(
                f.bookId,
                SUM(CASE WHEN f.type = com.nhnacademy.library.core.feedback.domain.FeedbackType.GOOD
                         THEN 1 ELSE 0 END),
                SUM(CASE WHEN f.type = com.nhnacademy.library.core.feedback.domain.FeedbackType.BAD
                         THEN 1 ELSE 0 END)
            )
            FROM SearchFeedback f
            WHERE f.searchSession.query = :query
              AND f.bookId = :bookId
            GROUP BY f.bookId
            """)
    Optional<BookFeedbackStatistics> calculateStatisticsByQueryAndBookId(
            @Param("query") String query,
            @Param("bookId") Long bookId
    );
    // 특정 검색어에서 발생한 모든 도서의 GOOD/BAD 피드백을 합산합니다.
    @Query("""
            SELECT new com.nhnacademy.library.core.feedback.dto.feedback.FeedbackCountStatistics(
                COALESCE(SUM(CASE WHEN f.type = com.nhnacademy.library.core.feedback.domain.FeedbackType.GOOD
                                  THEN 1 ELSE 0 END), 0),
                COALESCE(SUM(CASE WHEN f.type = com.nhnacademy.library.core.feedback.domain.FeedbackType.BAD
                                  THEN 1 ELSE 0 END), 0)
            )
            FROM SearchFeedback f
            WHERE f.searchSession.query = :query
            """)
    FeedbackCountStatistics calculateStatisticsByQuery(
            @Param("query") String query
    );

    // 특정 유저가 'Good' 피드백을 남긴 검색 피드백을 최신순으로 조회하는 쿼리 메서드
    @EntityGraph(attributePaths = "searchSession")
    List<SearchFeedback> findBySearchSessionUserIdAndTypeOrderByCreatedAtDesc(Long userId, FeedbackType type);
}
