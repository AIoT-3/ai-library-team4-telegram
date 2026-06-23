package com.nhnacademy.library.core.book.service.rag;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PromptTemplateTest {

    @Test
    void includesFeedbackAsSupportingInformationWhilePrioritizingRelevance() {
        String prompt = PromptTemplate.createJsonPrompt(
                "스프링 입문서 추천",
                "도서 데이터"
        );

        assertThat(prompt)
                .contains("사용자 피드백은 추천 판단의 보조 자료로만 활용하세요.")
                .contains("관련성을 가장 우선해서 평가하세요.")
                .contains("긍정 피드백이 많더라도 관련성이 낮으면 우선 추천하지 마세요.")
                .contains("피드백 정보가 없는 도서도 관련성이 높다면 정상적으로 추천하세요.")
                .contains("피드백 수가 적은 도서는 Context에 포함되지 않으므로 임의로 추측하지 마세요.");
    }
}
