package com.nhnacademy.library.core.book.service.search.strategy;

import com.nhnacademy.library.core.book.domain.SearchType;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class RagSearchStrategy implements SearchStrategy {

    private static final int RETRIEVAL_K = 100;
    private static final int RERANK_K = 5;
    private static final double RRF_SCORE_THRESHOLD = 0.02;

    private final HybridSearchStrategy hybridSearchStrategy;

    @Override
    public SearchType supports() {
        return SearchType.RAG;
    }

    @Override
    public Page<BookSearchResponse> search(
            Pageable pageable,
            BookSearchRequest request
    ) {
        Page<BookSearchResponse> retrievalResult =
                hybridSearchStrategy.search(
                        PageRequest.of(0, RETRIEVAL_K),
                        request
                );

        List<BookSearchResponse> topBooks = retrievalResult.getContent()
                .stream()
                .filter(book -> book.getRrfScore() != null)
                .filter(book ->
                        book.getRrfScore() >= RRF_SCORE_THRESHOLD
                )
                .sorted(Comparator.comparing(
                        BookSearchResponse::getRrfScore
                ).reversed())
                .limit(RERANK_K)
                .toList();

        log.info(
                "[RAG Top-K] Retrieval {}권 → Rerank {}권",
                retrievalResult.getNumberOfElements(),
                topBooks.size()
        );

        return new PageImpl<>(topBooks);
    }
}
