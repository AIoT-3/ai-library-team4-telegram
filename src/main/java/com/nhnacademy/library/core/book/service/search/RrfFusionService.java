package com.nhnacademy.library.core.book.service.search;

import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 키워드 검색과 벡터 검색의 순위를 RRF 점수로 결합하는 컴포넌트입니다.
 *
 * 검색 전략과 무관한 점수 계산, 중복 도서 병합, 유사도 복사 및 최종 정렬을
 * 전담합니다.
 */
@Component
public class RrfFusionService {

    private static final int RRF_K = 60;

    public List<BookSearchResponse> fuse(
            List<BookSearchResponse> keywordResults,
            List<BookSearchResponse> vectorResults
    ) {
        Map<Long, BookSearchResponse> booksById = new LinkedHashMap<>();
        Map<Long, Double> scoresById = new HashMap<>();

        addScores(keywordResults, booksById, scoresById, false);
        addScores(vectorResults, booksById, scoresById, true);

        List<BookSearchResponse> combined =
                new ArrayList<>(booksById.values());
        combined.forEach(book ->
                book.updateRrfScore(
                        scoresById.getOrDefault(book.getId(), 0.0)
                )
        );
        combined.sort(
                Comparator.comparing(BookSearchResponse::getRrfScore)
                        .reversed()
                        .thenComparing(BookSearchResponse::getId)
        );

        return combined;
    }

    private void addScores(
            List<BookSearchResponse> results,
            Map<Long, BookSearchResponse> booksById,
            Map<Long, Double> scoresById,
            boolean copySimilarity
    ) {
        for (int index = 0; index < results.size(); index++) {
            BookSearchResponse result = results.get(index);
            int rank = index + 1;

            BookSearchResponse stored = booksById.putIfAbsent(
                    result.getId(),
                    result
            );
            if (copySimilarity && stored != null) {
                stored.updateSimilarity(result.getSimilarity());
            }

            scoresById.merge(
                    result.getId(),
                    1.0 / (RRF_K + rank),
                    Double::sum
            );
        }
    }
}
