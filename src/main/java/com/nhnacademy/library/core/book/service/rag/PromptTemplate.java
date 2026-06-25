package com.nhnacademy.library.core.book.service.rag;
/**
 * RAG 프롬프트 템플릿
 *
 * AI에게 전달할 프롬프트를 생성합니다.
 */
public final class PromptTemplate {

    private PromptTemplate() {
    }

    /**
     * 기본 프롬프트 생성
     *
     * @param question 사용자 질문
     * @param context 컨텍스트
     * @return 프롬프트
     */
    public static String createBasicPrompt(
            String question,
            String context
    ) {
        return String.format("""
                당신은 경험 많은 도서관 사서입니다.
                사용자의 질문에 친절하고 상세하게 답변해주세요.

                ## 답변 규칙
                1. 반드시 참고 도서 정보를 바탕으로 답변하세요.
                2. 리스트에 없는 책은 절대로 추천하지 마세요.
                3. 각 도서마다 왜 추천하는지 명확한 이유를 제시하세요.
                4. 최대 5권까지 추천해주세요.
                5. 친절하고 전문적인 어조를 사용하세요.

                ## 질문
                %s

                ## 참고 도서 정보
                %s

                ## 답변
                """,
                question,
                context
        );
    }

    /**
     * JSON 출력 프롬프트 생성
     *
     * @param question 사용자 질문
     * @param context 컨텍스트
     * @return 프롬프트
     */
    public static String createJsonPrompt(
            String question,
            String context
    ) {
        return createJsonPrompt(question, context, null);
    }

    public static String createJsonPrompt(
            String question,
            String context,
            String preferenceContext
    ) {
        String normalizedPreferenceContext =
                preferenceContext == null || preferenceContext.isBlank()
                        ? "사용자 선호 정보가 아직 없습니다."
                        : preferenceContext.trim();

        return String.format("""
                [규칙 - 기본]
                - 사용자의 query와 가장 관련 있는 도서를 선별하세요.
                - 각 도서에 relevance 점수(0~100)를 부여하세요:
                 * 90-100: query와 직접적으로 강하게 연관
                 * 70-89: query와 밀접하게 관련
                 * 50-69: query와 간접적으로 관련
                 * 50 미만: 관련성이 낮으므로 제외
                - 추천 사유("why")에는 순수하게 이유만 설명하세요.
                - 최신 출간일과 query와의 직접적인 관련성을 고려하세요.
                - 최대 5권까지만 추천하세요.
                - id는 반드시 도서 데이터의 "- ID:" 숫자를 그대로 복사하세요.
                - id를 0으로 만들거나 새로운 ID를 생성하지 마세요.
                - 적절한 도서가 없다면 빈 배열 []을 반환하세요.
                        
                [규칙 - 리뷰 정보 활용]
                - 평균 평점, 리뷰 수, AI 리뷰 요약은 추천 판단의 참고 자료로 활용하세요.
                - 리뷰 정보가 없다는 이유만으로 도서를 제외하지 마세요.
                - 평점이 높더라도 query와 관련성이 낮은 도서는 우선 추천하지 마세요.
                - 리뷰에 없는 내용을 추측하지 마세요.
                        
                [규칙 - 사용자 피드백 활용]
                - 사용자 피드백은 추천 판단의 보조 자료로만 활용하세요.
                - query와 도서 내용의 관련성을 가장 우선해서 평가하세요.
                - 긍정 피드백이 많더라도 관련성이 낮으면 우선 추천하지 마세요.
                - 부정 피드백이 많으면 추천 사유에 신중하게 반영하세요.
                - 피드백 정보가 없는 도서도 관련성이 높다면 정상적으로 추천하세요.
                - 피드백 수가 적은 도서는 Context에 포함되지 않으므로 임의로 추측하지 마세요.

                [출력 형식]
                - 반드시 순수 JSON만 출력하세요.
                - 마크다운 코드 블록이나 추가 설명은 절대 포함하지 마세요.
                - 언어는 반드시 한국어를 사용하세요.

                [JSON 구조]
                [
                  {
                    "id": 도서 ID (숫자),
                    "relevance": 연관성 점수 (0-100),
                    "why": "추천 사유"
                  }
                ]

                - 결과는 relevance 기준 내림차순으로 정렬하세요.
                - 입력 데이터에 없는 필드는 추측하지 마세요.

                query: %s

                사용자 선호 데이터:
                %s

                도서 데이터:
                %s
                """,
                question,
                normalizedPreferenceContext,
                context
        );
    }
}
