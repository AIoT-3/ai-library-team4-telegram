package com.nhnacademy.library.playground;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Arrays;
import java.util.Comparator;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 검색 파이프라인을 작은 데이터부터 단계별로 직접 구현하는 학습 테스트입니다.
 *
 * <p>진행 순서:</p>
 * <ol>
 *     <li>키워드 검색: 정규화 -> 점수 계산 -> 정렬 -> Top-K</li>
 *     <li>벡터 유사도 검색</li>
 *     <li>RRF 병합</li>
 *     <li>페이지네이션</li>
 *     <li>실제 CSV 데이터로 성능 측정</li>
 *     <li>Repository/Service 구현으로 이전</li>
 * </ol>
 */
class SearchPipelineBuildUpPlaygroundTest {

    private final List<BookDocument> books = List.of(
            new BookDocument(1L, "자바의 정석", "남궁성", "자바 프로그래밍의 기본 원리"),
            new BookDocument(2L, "이것이 자바다", "신용권", "초보자를 위한 자바 입문서"),
            new BookDocument(3L, "모던 자바 인 액션", "라울 게이브리얼 우르마", "람다와 스트림"),
            new BookDocument(4L, "혼자 공부하는 파이썬", "윤인성", "파이썬 프로그래밍 입문"),
            new BookDocument(5L, "객체지향의 사실과 오해", "조영호", "객체지향 설계와 역할"),
            new BookDocument(6L, "스프링 부트와 AWS로 혼자 구현하는 웹 서비스", "이동욱", "자바 웹 개발")
    );

    @Test
    @DisplayName("1단계: 키워드가 많이 일치하는 도서부터 Top-K로 반환한다")
    void keywordSearchRanksByMatchedTokenCount() {
        String query = "자바 프로그래밍 입문";

        List<SearchResult> results = keywordSearch(books, query, 3);

        printResults(query, results);

        assertThat(results).hasSize(3);
        assertThat(results.getFirst().book().id()).isEqualTo(1L);
        assertThat(results.getFirst().score()).isEqualTo(2.0);
        assertThat(results)
                .extracting(result -> result.book().id())
                .containsExactly(1L, 2L, 4L);
    }

    private List<SearchResult> keywordSearch(
            List<BookDocument> documents,
            String query,
            int limit
    ) {
        List<String> queryTokens = Arrays.stream(
                        normalize(query).split("\\s+")
                )
                .filter(token -> !token.isBlank())
                .toList();

        return documents.stream()
                .map(document -> {
                    String searchText = normalize(document.searchText());
                    long matchedCount = queryTokens.stream()
                            .filter(searchText::contains)
                            .count();
                    return new SearchResult(document, matchedCount);
                })
                .filter(result -> result.score() > 0)
                .sorted(Comparator
                        .comparingDouble(SearchResult::score)
                        .reversed()
                        .thenComparingLong(result -> result.book().id()))
                .limit(limit)
                .toList();
    }

    private String normalize(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }

        return text.toLowerCase()
                .replaceAll("[^0-9a-z가-힣\\s]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    private void printResults(String query, List<SearchResult> results) {
        System.out.println();
        System.out.println("==== Pipeline Step 1: Keyword Search ====");
        System.out.println("query      = " + query);
        System.out.println("normalized = " + normalize(query));

        for (int i = 0; i < results.size(); i++) {
            SearchResult result = results.get(i);
            System.out.printf(
                    "%d. score=%.1f | id=%d | %s%n",
                    i + 1,
                    result.score(),
                    result.book().id(),
                    result.book().title()
            );
        }
    }

    private record BookDocument(
            long id,
            String title,
            String author,
            String content
    ) {
        String searchText() {
            return String.join(" ", title, author, content);
        }
    }

    private record SearchResult(BookDocument book, double score) {
    }
}
