package com.nhnacademy.library.core.personalization;

import com.nhnacademy.library.core.feedback.dto.feedback.UserFeedbackProfile;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 사용자 피드백 기반 선호 Context 생성
 */
@Component
public class UserPreferenceContextBuilder {

    /**
     * 사용자 피드백 프로필을 LLM이 참고할 수 있는 텍스트 Context로 만든다.
     */
    public String build(UserFeedbackProfile profile) {
        if (profile == null || profile.isEmpty()) {
            return "사용자 선호 정보가 아직 없습니다.";
        }

        StringBuilder builder = new StringBuilder();

        builder.append("[사용자 선호 정보]\n");

        appendSection(builder, "좋아요를 누른 검색어", profile.likedQueries());
        appendSection(builder, "싫어요를 누른 검색어", profile.dislikedQueries());
        appendSection(builder, "좋아요를 누른 도서", profile.likedBookTitles());
        appendSection(builder, "싫어요를 누른 도서", profile.dislikedBookTitles());

        builder.append("\n");
        builder.append("위 정보는 사용자가 직접 남긴 GOOD/BAD 피드백을 기반으로 합니다.\n");
        builder.append("현재 질문을 최우선으로 판단하고, 사용자 선호 정보는 보조 기준으로만 사용하세요.");

        return builder.toString().trim();
    }

    private void appendSection(StringBuilder sb, String title, List<String> values) {
        if (values == null || values.isEmpty()) {
            return;
        }
        sb.append("\n").append(title).append(":\n");
        for (String value : values) {
            sb.append("- ").append(value).append("\n");
        }
    }
}
