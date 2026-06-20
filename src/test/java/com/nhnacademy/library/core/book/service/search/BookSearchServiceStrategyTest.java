package com.nhnacademy.library.core.book.service.search;

import com.nhnacademy.library.core.book.domain.SearchType;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.book.service.search.strategy.SearchStrategy;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookSearchServiceStrategyTest {

    @Test
    void selectsStrategyMatchingSearchType() {
        SearchStrategy keywordStrategy = strategy(SearchType.KEYWORD);
        SearchStrategy vectorStrategy = strategy(SearchType.VECTOR);
        BookSearchService service = new BookSearchService(
                List.of(keywordStrategy, vectorStrategy)
        );
        Pageable pageable = PageRequest.of(0, 10);
        BookSearchRequest request = new BookSearchRequest(
                "자바",
                null,
                SearchType.VECTOR,
                null,
                false
        );
        Page<BookSearchResponse> expected = Page.empty(pageable);
        when(vectorStrategy.search(pageable, request)).thenReturn(expected);

        var result = service.searchBooks(pageable, request);

        assertThat(result.books()).isSameAs(expected);
        verify(vectorStrategy).search(pageable, request);
        verify(keywordStrategy, never()).search(pageable, request);
    }

    private SearchStrategy strategy(SearchType searchType) {
        SearchStrategy strategy = mock(SearchStrategy.class);
        when(strategy.supports()).thenReturn(searchType);
        return strategy;
    }
}
