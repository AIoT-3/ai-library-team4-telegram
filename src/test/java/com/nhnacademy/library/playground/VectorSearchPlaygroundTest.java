package com.nhnacademy.library.playground;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * DB, Spring AI, pgvector 없이 벡터 검색과 RRF를 손으로 확인하는 실습용 테스트입니다.
 */
class VectorSearchPlaygroundTest {

    private static final Pattern SPACES = Pattern.compile("\\s+");
    private static final int RRF_K = 60;

    private final List<Document> documents = List.of(
            new Document(1L, "빨간 사과", "달콤하고 아삭한 빨간 과일"),
            new Document(2L, "초록 사과", "상큼한 초록색 과일"),
            new Document(3L, "딸기", "빨갛고 달콤한 작은 과일"),
            new Document(4L, "스프링 입문", "자바 백엔드 웹 프레임워크 기초"),
            new Document(5L, "컴퓨터 구조", "CPU 메모리 운영체제 작동 원리")
    );

    @Test
    @DisplayName("자연어 입력을 전처리하고 벡터 검색으로 가까운 문서를 찾는다")
    void vectorSearchPractice() {
        String userInput = "  빨간색 과일 찾아줘!!! ";

        String normalized = normalize(userInput);
        List<ScoredDocument> results = vectorSearch(normalized, 3);

        System.out.println("query = " + normalized);
        results.forEach(result -> System.out.printf(
                "vector rank title=%s, similarity=%.4f%n", // 벡터 검색 결과 출력
                result.document().title(),
                result.score()
        ));

        assertThat(normalized).isEqualTo("빨간색 과일 찾아줘");
        assertThat(results).extracting(result -> result.document().title())
                .containsExactly("빨간 사과", "딸기", "초록 사과");
    }

    @Test
    @DisplayName("키워드 검색과 벡터 검색 결과를 RRF로 합친다")
    void hybridSearchWithRrfPractice() {
        String query = normalize("빨간 과일");

        List<ScoredDocument> keywordResults = keywordSearch(query, 3); // 키워드 검색 결과
        List<ScoredDocument> vectorResults = vectorSearch(query, 3); // 벡터 검색 결과
        List<ScoredDocument> fusedResults = rrf(keywordResults, vectorResults); // rrf 순위 결과

        System.out.println("keyword results");
        keywordResults.forEach(result -> System.out.printf(
                "keyword rank title=%s, score=%.4f%n",
                result.document().title(),
                result.score()
        ));

        System.out.println("vector results");
        vectorResults.forEach(result -> System.out.printf(
                "vector rank title=%s, similarity=%.4f%n",
                result.document().title(),
                result.score()
        ));

        System.out.println("rrf results");
        fusedResults.forEach(result -> System.out.printf(
                "rrf rank title=%s, rrfScore=%.6f%n",
                result.document().title(),
                result.score()
        ));

        assertThat(fusedResults.getFirst().document().title()).isEqualTo("빨간 사과");
        assertThat(fusedResults).extracting(result -> result.document().title())
                .contains("딸기", "초록 사과");
    }
    /**
     *  "  빨간색    과일    찾아줘  "
     *  소문자 변환
     *  특수문자를 공백으로 치환
     *  여러 공백을 한 칸으로 축소
     *  " 빨간색 과일 찾아줘 "
     *  앞뒤 공백 제거
     *  "빨간색 과일 찾아줘"
     *
     */
    private String normalize(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        String removedSpecialChars = lower.replaceAll("[^0-9a-z가-힣\\s]", " ");
        return SPACES.matcher(removedSpecialChars).replaceAll(" ").trim();
        // 여러 공백을 한칸으로 줄이고, 앞뒤 공백 제거, 줄바꿈, 탭 등을 공백 하나로 정규화 -> SPACES
    }

    /**
     *
     * @param query
     * @param limit
     * @return
     *
     * Query
     * -> Tokenize
     * -> 모든 document 순회
     * -> document마다 keyword 검색
     * -> ScoredDocument로 감싸기
     * -> Score < 0 은 버리기 (검색어와 겹치는 문서가 아님)
     * -> Score 높은 순 정렬
     * -> limit개 반환
     */
    private List<ScoredDocument> keywordSearch(String query, int limit) { // 키워드 검색
        Set<String> queryTokens = tokenize(query); // 토큰화 "빨간 과일" -> ["빨간"],["과일"]

        return documents.stream() // 전체 문서를 하나씩 읽음
                .map(document -> new ScoredDocument(document, keywordScore(queryTokens, document)))
                .filter(result -> result.score() > 0)
                .sorted(Comparator.comparingDouble(ScoredDocument::score).reversed())
                .limit(limit)
                .toList();
    }

    private double keywordScore(Set<String> queryTokens, Document document) {
        Set<String> documentTokens = tokenize(document.title() + " " + document.content());
        int matchCount = 0;

        for (String queryToken : queryTokens) {
            if (documentTokens.contains(queryToken)) {
                matchCount++;
            }
        }

        return matchCount;
    }

    private List<ScoredDocument> vectorSearch(String query, int limit) {
        double[] queryVector = embed(query);

        return documents.stream()
                .map(document -> new ScoredDocument(
                        document,
                        cosineSimilarity(queryVector, embed(document.title() + " " + document.content()))
                ))
                .sorted(Comparator.comparingDouble(ScoredDocument::score).reversed())
                .limit(limit)
                .toList();
    }

    private List<ScoredDocument> rrf(List<ScoredDocument> keywordResults, List<ScoredDocument> vectorResults) {
        Map<Long, Double> scores = new HashMap<>();
        Map<Long, Document> documentMap = new HashMap<>();

        accumulateRrfScore(keywordResults, scores, documentMap);
        accumulateRrfScore(vectorResults, scores, documentMap);

        return scores.entrySet().stream()
                .map(entry -> new ScoredDocument(documentMap.get(entry.getKey()), entry.getValue()))
                .sorted(Comparator.comparingDouble(ScoredDocument::score).reversed())
                .toList();
    }

    private void accumulateRrfScore(
            List<ScoredDocument> rankedResults,
            Map<Long, Double> scores,
            Map<Long, Document> documentMap
    ) {
        for (int i = 0; i < rankedResults.size(); i++) {
            ScoredDocument result = rankedResults.get(i);
            long id = result.document().id();
            int rank = i + 1;

            scores.merge(id, 1.0 / (RRF_K + rank), Double::sum);
            documentMap.putIfAbsent(id, result.document());
        }
    }

    private Set<String> tokenize(String text) {
        String[] parts = normalize(text).split(" ");
        Set<String> tokens = new LinkedHashSet<>();

        for (String part : parts) {
            if (!part.isBlank()) {
                tokens.add(part);
            }
        }

        return tokens;
    }

    private double[] embed(String text) {
        List<double[]> vectors = new ArrayList<>();

        for (String token : tokenize(text)) {
            vectors.add(tokenVector(token));
        }

        double[] average = new double[5];
        for (double[] vector : vectors) {
            for (int i = 0; i < average.length; i++) {
                average[i] += vector[i];
            }
        }

        if (vectors.isEmpty()) {
            return average;
        }

        for (int i = 0; i < average.length; i++) {
            average[i] /= vectors.size();
        }

        return average;
    }

    private double[] tokenVector(String token) {
        return switch (token) {
            case "빨간", "빨간색", "빨갛고" -> new double[]{1.0, 0.0, 0.0, 0.0, 0.0};
            case "초록", "초록색" -> new double[]{0.2, 0.0, 0.0, 0.0, 0.0};
            case "과일", "사과", "딸기" -> new double[]{0.0, 1.0, 0.0, 0.0, 0.0};
            case "달콤한", "상큼한", "아삭한" -> new double[]{0.0, 0.4, 0.0, 0.0, 0.0};
            case "자바", "스프링", "백엔드", "프레임워크" -> new double[]{0.0, 0.0, 1.0, 0.0, 0.0};
            case "컴퓨터", "cpu", "메모리", "운영체제" -> new double[]{0.0, 0.0, 0.0, 1.0, 0.0};
            case "입문", "기초", "원리" -> new double[]{0.0, 0.0, 0.0, 0.0, 0.5};
            default -> new double[]{0.0, 0.0, 0.0, 0.0, 0.0};
        };
    }

    private double cosineSimilarity(double[] a, double[] b) {
        double dot = 0.0;
        double normA = 0.0;
        double normB = 0.0;

        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }

        if (normA == 0.0 || normB == 0.0) {
            return 0.0;
        }

        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private record Document(long id, String title, String content) {
    }

    private record ScoredDocument(Document document, double score) {
    }
}
