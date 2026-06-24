package com.nhnacademy.library.external.telegram.formatter;

import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackResponse;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackStats;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Telegram 피드백 통계 명령의 응답 메시지를 생성합니다.
 */
@Component
public class TelegramFeedbackFormatter {

    public String formatQueryStats(
            String query,
            FeedbackStats stats
    ) {
        return """
                "%s" 피드백 통계

                ▶ 좋았음: %d건
                ▶ 별로였음: %d건
                ▶ 전체: %d건
                ▶ 긍정 비율: %.1f%%
                ▶ 피드백 점수: %.3f
                """.formatted(
                query,
                stats.goodCount(),
                stats.badCount(),
                stats.totalCount(),
                stats.goodRatio() * 100,
                stats.feedbackScore()
        ).stripTrailing();
    }

    public String formatUserFeedback(List<FeedbackResponse> feedbacks) {
        if (feedbacks.isEmpty()) {
            return "아직 남긴 피드백이 없습니다.";
        }

        StringBuilder message = new StringBuilder("최근 내 피드백\n\n");

        int limit = Math.min(feedbacks.size(), 10);

        for (int i = 0; i < limit; i++) {
            FeedbackResponse feedback = feedbacks.get(i);

            String typeText = switch (feedback.type()) {
                case GOOD -> "좋음";
                case BAD -> "별로임";
            };

            message.append(i + 1)
                    .append(". ")
                    .append(feedback.bookTitle())
                    .append('\n')
                    .append("평가: ")
                    .append(typeText)
                    .append('\n')
                    .append("검색어: ")
                    .append(feedback.query());

            if (i < limit - 1) {
                message.append("\n\n");
            }
        }

        return message.toString();
    }
}
