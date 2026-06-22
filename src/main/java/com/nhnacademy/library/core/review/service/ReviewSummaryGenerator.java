package com.nhnacademy.library.core.review.service;

import com.nhnacademy.library.core.book.service.ai.BookAiService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/**
 * 기존 리뷰 요약과 새 리뷰를 프롬프트로 구성하여 AI 요약을 생성합니다.
 *
 *   리뷰 목록
 *   → 평점과 내용을 문자열로 변환
 *   → 기존 AI 요약 존재 여부 확인
 *   → 프롬프트 생성
 *   → AI 호출
 *   → 요약 문자열 반환
 */
@Component
@RequiredArgsConstructor
public class ReviewSummaryGenerator {

    private final BookAiService bookAiService;

    public String generate(ReviewSummaryPreparation preparation) {
        String reviews = preparation.reviews().stream()
                .map(review -> "- 평점 %d/5: %s".formatted(
                        review.rating(),
                        review.content()
                ))
                .collect(Collectors.joining("\n"));
        // null이면 기존 요약 없음
        String previousSummary = preparation.previousSummary() == null
                ? "없음"
                : preparation.previousSummary();

        String prompt = """
                다음은 '%s' 도서의 리뷰 정보입니다.
                기존 요약과 새 리뷰를 합쳐 한국어로 간결하게 다시 요약하세요.

                요구사항:
                - 장점, 단점, 추천 대상을 포함하세요.
                - 리뷰에 없는 사실을 만들지 마세요.
                - 결과는 요약 본문만 반환하세요.

                기존 요약:
                %s

                새 리뷰:
                %s
                """.formatted(
                preparation.bookTitle(),
                previousSummary,
                reviews
        );
        // AI 호출
        return bookAiService.askAboutBooks(prompt).trim();
    }
}
