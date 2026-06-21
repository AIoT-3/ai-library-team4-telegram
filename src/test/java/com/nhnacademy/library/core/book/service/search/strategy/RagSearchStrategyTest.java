package com.nhnacademy.library.core.book.service.search.strategy;

import com.nhnacademy.library.core.book.domain.SearchType;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RagSearchStrategyTest {

    @Test
    void filtersSortsAndLimitsRagCandidates() {
        HybridSearchStrategy hybridSearchStrategy =
                mock(HybridSearchStrategy.class);
        RagSearchStrategy strategy =
                new RagSearchStrategy(hybridSearchStrategy);
        BookSearchRequest request = new BookSearchRequest(
                "자바",
                null,
                SearchType.RAG,
                new float[]{1.0f, 2.0f},
                false
        );
        List<BookSearchResponse> candidates = List.of(
                book(1L, 0.021),
                book(2L, 0.050),
                book(3L, 0.019),
                book(4L, 0.040),
                book(5L, 0.030),
                book(6L, 0.025),
                book(7L, 0.022)
        );
        PageRequest retrievalPage = PageRequest.of(0, 100);
        when(hybridSearchStrategy.search(retrievalPage, request))
                .thenReturn(new PageImpl<>(candidates, retrievalPage, candidates.size()));

        var result = strategy.search(Pageable.unpaged(), request);

        assertThat(result.getContent())
                .extracting(BookSearchResponse::getId)
                .containsExactly(2L, 4L, 5L, 6L, 7L);
        verify(hybridSearchStrategy).search(retrievalPage, request);
    }

    @Test
    void fallsBackToHighestScoresWhenThresholdRemovesEverything() {
        HybridSearchStrategy hybridSearchStrategy =
                mock(HybridSearchStrategy.class);
        RagSearchStrategy strategy =
                new RagSearchStrategy(hybridSearchStrategy);
        BookSearchRequest request = new BookSearchRequest(
                "자바",
                null,
                SearchType.RAG,
                new float[]{1.0f, 2.0f},
                false
        );
        List<BookSearchResponse> candidates = List.of(
                book(1L, 0.016),
                book(2L, 0.019),
                book(3L, 0.017)
        );
        PageRequest retrievalPage = PageRequest.of(0, 100);
        when(hybridSearchStrategy.search(retrievalPage, request))
                .thenReturn(new PageImpl<>(
                        candidates,
                        retrievalPage,
                        candidates.size()
                ));

        var result = strategy.search(Pageable.unpaged(), request);

        assertThat(result.getContent())
                .extracting(BookSearchResponse::getId)
                .containsExactly(2L, 3L, 1L);
    }

    private BookSearchResponse book(long id, double rrfScore) {
        BookSearchResponse book = new BookSearchResponse(
                id,
                "isbn-" + id,
                "책 " + id,
                null,
                "저자",
                "출판사",
                BigDecimal.ZERO,
                null,
                null,
                "내용"
        );
        book.updateRrfScore(rrfScore);
        return book;
    }
}
