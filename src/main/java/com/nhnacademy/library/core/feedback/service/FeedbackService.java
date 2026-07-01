package com.nhnacademy.library.core.feedback.service;

import com.nhnacademy.library.core.feedback.domain.BookSearchSession;
import com.nhnacademy.library.core.feedback.domain.FeedbackType;
import com.nhnacademy.library.core.feedback.domain.SearchFeedback;
import com.nhnacademy.library.core.feedback.dto.feedback.*;
import com.nhnacademy.library.core.feedback.repository.BookSearchSessionRepository;
import com.nhnacademy.library.core.feedback.repository.SearchFeedbackRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 검색 세션 생성, 피드백 저장 및 피드백 통계 조회를 담당합니다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FeedbackService {

    private final BookSearchSessionRepository searchSessionRepository;
    private final SearchFeedbackRepository feedbackRepository;

    /**
     * Telegram 검색 한 건을 피드백 연결용 세션으로 저장합니다.
     */
    @Transactional
    public Long createSearchSession(Long userId, String query) {
        BookSearchSession session =
                BookSearchSession.create(userId, query);
        return searchSessionRepository.save(session).getId();
    }

    /**
     * 도서 피드백을 새로 저장하거나 기존 GOOD/BAD 값을 변경합니다.
     */
    @Transactional
    public Long recordFeedback(FeedbackRequest request) {
        validateRequest(request);

        BookSearchSession session = searchSessionRepository
                .findById(request.searchSessionId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "검색 세션을 찾을 수 없습니다."
                ));

        if (!session.getUserId().equals(request.userId())) {
            throw new IllegalArgumentException(
                    "다른 사용자의 검색 세션에는 피드백을 남길 수 없습니다."
            );
        }

        return feedbackRepository
                .findBySearchSessionIdAndBookId(
                        request.searchSessionId(),
                        request.bookId()
                )
                .map(existing -> {
                    existing.updateType(request.type());
                    return existing.getId();
                })
                .orElseGet(() -> saveNewFeedback(request, session));
    }

    /**
     * 도서의 전체 GOOD/BAD 통계를 조회합니다.
     */
    public FeedbackStats getBookFeedbackStats(Long bookId) {
        validatePositiveId(bookId, "도서 ID");

        return feedbackRepository
                .calculateStatisticsByBookIds(List.of(bookId))
                .stream()
                .findFirst()
                .map(FeedbackStats::from)
                .orElseGet(FeedbackStats::empty);
    }

    /**
     * 동일 검색어에서 특정 도서에 남겨진 피드백 통계를 조회합니다.
     */
    public FeedbackStats getQueryBookFeedbackStats(
            String query,
            Long bookId
    ) {
        validateQuery(query);
        validatePositiveId(bookId, "도서 ID");

        return feedbackRepository
                .calculateStatisticsByQueryAndBookId(
                        query.trim(),
                        bookId
                )
                .map(FeedbackStats::from)
                .orElseGet(FeedbackStats::empty);
    }

    /**
     * 동일 검색어에서 발생한 모든 도서 피드백을 합산합니다.
     */
    public FeedbackStats getQueryFeedbackStats(String query) {
        validateQuery(query);

        FeedbackCountStatistics statistics =
                feedbackRepository.calculateStatisticsByQuery(query.trim());
        if (statistics == null) {
            return FeedbackStats.empty();
        }
        return FeedbackStats.from(
                statistics.goodCount(),
                statistics.badCount()
        );
    }

    /**
     * 여러 도서의 통계를 한 번의 집계 쿼리로 조회합니다.
     *
     * 피드백이 없는 도서도 빈 통계로 결과 Map에 포함합니다.
     */
    public Map<Long, FeedbackStats> getBookFeedbackStats(
            List<Long> bookIds
    ) {
        if (bookIds == null || bookIds.isEmpty()) {
            return Map.of();
        }

        List<Long> distinctBookIds = bookIds.stream()
                .peek(id -> validatePositiveId(id, "도서 ID"))
                .distinct()
                .toList();

        Map<Long, BookFeedbackStatistics> statisticsByBookId =
                feedbackRepository
                        .calculateStatisticsByBookIds(distinctBookIds)
                        .stream()
                        .collect(Collectors.toMap(
                                BookFeedbackStatistics::bookId,
                                Function.identity()
                        ));

        Map<Long, FeedbackStats> result = new LinkedHashMap<>();
        for (Long bookId : distinctBookIds) {
            result.put(
                    bookId,
                    FeedbackStats.from(
                            statisticsByBookId.get(bookId)
                    )
            );
        }
        return Map.copyOf(result);
    }

    /**
     * 사용자가 남긴 피드백을 최신순으로 조회합니다.
     */
    public List<FeedbackResponse> getUserFeedback(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException(
                    "사용자 ID는 필수입니다."
            );
        }
        return feedbackRepository
                .findBySearchSessionUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(FeedbackResponse::from)
                .toList();
    }

    /**
     * 최근 N일간 생성된 피드백을 최신순으로 조회합니다.
     */
    public List<FeedbackResponse> getRecentFeedback(int days) {
        if (days < 1 || days > 30) {
            throw new IllegalArgumentException(
                    "조회 기간은 1일에서 30일 사이여야 합니다."
            );
        }

        return feedbackRepository
                .findByCreatedAtAfterOrderByCreatedAtDesc(
                        OffsetDateTime.now().minusDays(days)
                )
                .stream()
                .map(FeedbackResponse::from)
                .toList();
    }

    private Long saveNewFeedback(
            FeedbackRequest request,
            BookSearchSession session
    ) {
        SearchFeedback feedback = SearchFeedback.create(
                session,
                request.bookId(),
                request.type()
        );
        return feedbackRepository.save(feedback).getId();
    }

    private void validateRequest(FeedbackRequest request) {
        if (request == null) {
            throw new IllegalArgumentException(
                    "피드백 요청은 필수입니다."
            );
        }
        if (request.userId() == null) {
            throw new IllegalArgumentException(
                    "user ID는 필수입니다."
            );
        }
        validatePositiveId(
                request.searchSessionId(),
                "검색 세션 ID"
        );
        validatePositiveId(request.bookId(), "도서 ID");
        if (request.type() == null) {
            throw new IllegalArgumentException(
                    "피드백 유형은 필수입니다."
            );
        }
    }

    private void validateQuery(String query) {
        if (query == null || query.isBlank()) {
            throw new IllegalArgumentException(
                    "검색어는 필수입니다."
            );
        }
        if (query.trim().length() > 500) {
            throw new IllegalArgumentException(
                    "검색어는 500자를 초과할 수 없습니다."
            );
        }
    }

    private void validatePositiveId(Long id, String fieldName) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    fieldName + "는 양수여야 합니다."
            );
        }
    }
    /**
     * 개인 프로필 조회 추가
     */
    public UserFeedbackProfile getUserFeedbackProfile(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("사용자 ID는 필수입니다.");
        }

        List<FeedbackResponse> feedbacks = getUserFeedback(userId);

        List<String> likedQueries = feedbacks.stream()
                .filter(feedback -> feedback.type() == FeedbackType.GOOD)
                .map(FeedbackResponse::query)
                .filter(query -> query != null && !query.isBlank())
                .distinct()
                .limit(10)
                .toList();

        List<String> dislikedQueries = feedbacks.stream()
                .filter(feedback -> feedback.type() == FeedbackType.BAD)
                .map(FeedbackResponse::query)
                .filter(query -> query != null && !query.isBlank())
                .distinct()
                .limit(10)
                .toList();

        List<String> likedBookTitles = feedbacks.stream()
                .filter(feedback -> feedback.type() == FeedbackType.GOOD)
                .map(this::formatBookLabel)
                .distinct()
                .limit(10)
                .toList();

        List<String> dislikedBookTitles = feedbacks.stream()
                .filter(feedback -> feedback.type() == FeedbackType.BAD)
                .map(this::formatBookLabel)
                .distinct()
                .limit(10)
                .toList();

        return new UserFeedbackProfile(
                userId,
                likedQueries,
                dislikedQueries,
                likedBookTitles,
                dislikedBookTitles
        );
    }

    public FeedbackLikedBooksResponse getRecentLikedBooks(Long chatId){
        List<SearchFeedback>feedbacks = feedbackRepository.findBySearchSessionUserIdAndTypeOrderByCreatedAtDesc(chatId, FeedbackType.GOOD);
        List<Long> distinctBookIds = feedbacks.stream()
                .map(SearchFeedback::getBookId)
                .distinct()
                .limit(20)
                .toList();

        return new FeedbackLikedBooksResponse(chatId, distinctBookIds);
    }

    private String formatBookLabel(FeedbackResponse feedback) {
        if (feedback.bookTitle() != null && !feedback.bookTitle().isBlank()) {
            return feedback.bookTitle();
        }
        return "도서 ID: " + feedback.bookId();
    }
}
