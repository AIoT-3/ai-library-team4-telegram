package com.nhnacademy.library.core.book.service.search.strategy;

import com.nhnacademy.library.core.book.domain.SearchType;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.book.repository.BookRepository;
import com.nhnacademy.library.core.book.service.embedding.EmbeddingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class HybridSearchStrategy implements SearchStrategy {
    /**
     * RRF_K = 순위별 점수 차이 조절
     * CANDIDATE_SIZE = 후보 도서 수
     */
    private static final int RRF_K = 60;
    private static final int CANDIDATE_SIZE = 100;

    private final BookRepository bookRepository;
    private final EmbeddingService embeddingService;

    @Override
    public SearchType supports() {
        return SearchType.HYBRID;
    }

    @Override
    public Page<BookSearchResponse> search(
            Pageable pageable,
            BookSearchRequest request
    ) {
        if (!StringUtils.hasText(request.keyword())) {
            return Page.empty(pageable);
        }

        String keyword = request.keyword().trim();
        Pageable candidatePage = PageRequest.of(0, CANDIDATE_SIZE);

        BookSearchRequest keywordRequest = new BookSearchRequest(
                keyword,
                request.isbn(),
                SearchType.KEYWORD,
                null,
                request.warmUp()
        );
        List<BookSearchResponse> keywordResults =
                bookRepository.search(candidatePage, keywordRequest).getContent();

        float[] queryVector = request.vector() != null
                ? request.vector()
                : embeddingService.getEmbedding(keyword);
        BookSearchRequest vectorRequest = new BookSearchRequest(
                keyword,
                request.isbn(),
                SearchType.VECTOR,
                queryVector,
                request.warmUp()
        );
        List<BookSearchResponse> vectorResults =
                bookRepository.vectorSearch(candidatePage, vectorRequest).getContent();

        List<BookSearchResponse> rankedResults =
                combineWithRrf(keywordResults, vectorResults);

        return toPage(rankedResults, pageable);
    }

    private List<BookSearchResponse> combineWithRrf(
            List<BookSearchResponse> keywordResults,
            List<BookSearchResponse> vectorResults
    ) {
        Map<Long, BookSearchResponse> booksById = new LinkedHashMap<>();
        Map<Long, Double> scoresById = new HashMap<>();

        addScores(keywordResults, booksById, scoresById, false);
        addScores(vectorResults, booksById, scoresById, true);

        List<BookSearchResponse> combined = new ArrayList<>(booksById.values());
        combined.forEach(book ->
                book.updateRrfScore(scoresById.getOrDefault(book.getId(), 0.0))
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

    private Page<BookSearchResponse> toPage(
            List<BookSearchResponse> results,
            Pageable pageable
    ) {
        int start = Math.toIntExact(pageable.getOffset());
        if (start >= results.size()) {
            return new PageImpl<>(List.of(), pageable, results.size());
        }

        int end = Math.min(start + pageable.getPageSize(), results.size());
        return new PageImpl<>(
                results.subList(start, end),
                pageable,
                results.size()
        );
    }
}
