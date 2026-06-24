package com.nhnacademy.library.core.book.service.rag;

import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackStats;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * RAG 검색 결과를 LLM 프롬프트에 삽입할 텍스트 컨텍스트로 변환합니다.
 *
 * 도서의 핵심 필드와 검색 점수를 포함하고, 도서 설명 길이를 제한하여 입력 토큰이
 * 과도하게 증가하지 않도록 합니다.
 */
public final class RagContextBuilder {

    private static final int CONTENT_LIMIT = 300;
    private static final int REVIEW_SUMMARY_LIMIT = 300;
    private static final long MIN_FEEDBACK_COUNT = 5;

    private RagContextBuilder() {
    }

    public static String build(List<BookSearchResponse> books) {
        return build(books, Map.of());
    }

    public static String build(
            List<BookSearchResponse> books,
            Map<Long, FeedbackStats> feedbackStats
    ) {
        StringBuilder context = new StringBuilder("## 도서 정보\n\n");

        for (int i = 0; i < books.size(); i++) {
            BookSearchResponse book = books.get(i);
            FeedbackStats feedback = feedbackStats.getOrDefault(
                    book.getId(),
                    FeedbackStats.empty()
            );

            context.append("### 도서 ").append(i + 1).append("\n");
            context.append("- ID: ").append(book.getId()).append("\n");
            context.append("- 제목: ").append(valueOrUnknown(book.getTitle())).append("\n");
            context.append("- 저자: ").append(valueOrUnknown(book.getAuthorName())).append("\n");
            context.append("- 출판사: ").append(valueOrUnknown(book.getPublisherName())).append("\n");

            if (StringUtils.hasText(book.getBookContent())) {
                String content = book.getBookContent().trim();
                if (content.length() > CONTENT_LIMIT) {
                    content = content.substring(0, CONTENT_LIMIT) + "...";
                }
                context.append("- 내용: ").append(content).append("\n");
            }

            if (book.getSimilarity() != null) {
                context.append("- 벡터 유사도: ")
                        .append(String.format(
                                Locale.ROOT,
                                "%.1f%%",
                                book.getSimilarity() * 100
                        ))
                        .append("\n");
            }

            if (book.getRrfScore() != null) {
                context.append("- 하이브리드 종합 점수: ")
                        .append(String.format(
                                Locale.ROOT,
                                "%.4f",
                                book.getRrfScore()
                        ))
                        .append("\n");
            }

            if (book.getReviewCount() != null
                    && book.getReviewCount() > 0) {
                context.append("- 리뷰 수: ")
                        .append(book.getReviewCount())
                        .append("개\n");
            }

            if (book.getAverageRating() != null) {
                context.append("- 평균 평점: ")
                        .append(String.format(
                                Locale.ROOT,
                                "%.2f/5.00",
                                book.getAverageRating()
                        ))
                        .append("\n");
            }

            if (StringUtils.hasText(book.getReviewSummary())) {
                context.append("- AI 리뷰 요약: ")
                        .append(limitLength(
                                book.getReviewSummary(),
                                REVIEW_SUMMARY_LIMIT
                        ))
                        .append("\n");
            }

            if (feedback.hasMinimumCount(MIN_FEEDBACK_COUNT)) {
                context.append("- 사용자 피드백: 좋았음 ")
                        .append(feedback.goodCount())
                        .append("건, 별로였음 ")
                        .append(feedback.badCount())
                        .append("건, 긍정 비율 ")
                        .append(String.format(
                                Locale.ROOT,
                                "%.1f%%",
                                feedback.goodRatio() * 100
                        ))
                        .append("\n");
            }

            context.append("\n");
        }

        return context.toString();
    }

    private static String valueOrUnknown(String value) {
        return StringUtils.hasText(value) ? value : "정보 없음";
    }

    private static String limitLength(String value, int limit) {
        String normalized = value.trim();
        return normalized.length() > limit
                ? normalized.substring(0, limit) + "..."
                : normalized;
    }
}
