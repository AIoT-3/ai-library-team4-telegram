package com.nhnacademy.library.core.book.service.search;

import com.nhnacademy.library.core.book.domain.SearchType;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.book.dto.BookSearchResult;
import com.nhnacademy.library.core.book.service.search.strategy.SearchStrategy;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 요청된 검색 유형에 맞는 {@link SearchStrategy}를 선택해 실행하는 검색 진입점입니다.
 * 키워드, 벡터, 하이브리드, RAG 검색의 구체적인 구현은 각 Strategy에 위임합니다.
 */
@Service
@Transactional(readOnly = true)
public class BookSearchService {

    private final Map<SearchType, SearchStrategy> strategies;

    public BookSearchService(List<SearchStrategy> strategies) {
        this.strategies = new EnumMap<>(SearchType.class);

        for (SearchStrategy strategy : strategies) {
            SearchStrategy previous = this.strategies.put(
                    strategy.supports(),
                    strategy
            );
            if (previous != null) {
                throw new IllegalStateException(
                        "검색 전략이 중복되었습니다: " + strategy.supports()
                );
            }
        }
    }

    /**
     * 도서 검색
     * 검색 타입에 따라 키워드, 벡터 검색 수행
     * @param pageable
     * @param request
     * @return
     */
    public BookSearchResult searchBooks(
            Pageable pageable,
            BookSearchRequest request
    ) {
        SearchStrategy strategy = strategies.get(request.searchType());
        if (strategy == null) {
            throw new IllegalArgumentException(
                    "지원하지 않는 검색 타입입니다: " + request.searchType()
            );
        }

        Page<BookSearchResponse> books = strategy.search(pageable, request);
        return new BookSearchResult(books);
    }
}
