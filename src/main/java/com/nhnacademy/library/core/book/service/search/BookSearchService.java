package com.nhnacademy.library.core.book.service.search;

import com.nhnacademy.library.core.book.domain.SearchType;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.book.dto.BookSearchResult;
import com.nhnacademy.library.core.book.repository.BookRepository;
import com.nhnacademy.library.core.book.service.embedding.EmbeddingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookSearchService {

    private final EmbeddingService embeddingService;
    private final BookRepository bookRepository;
    private final HybridBookSearchService hybridBookSearchService;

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
        Page<BookSearchResponse> books;

        if (request.searchType() == SearchType.HYBRID) {
            books = hybridBookSearchService.search(pageable, request);
        } else if (request.searchType() == SearchType.VECTOR) {
            if (!StringUtils.hasText(request.keyword())) {
                return new BookSearchResult(Page.empty(pageable));
            }

            float[] vector = embeddingService.getEmbedding(request.keyword().trim());
            BookSearchRequest vectorRequest = new BookSearchRequest(
                    request.keyword(),
                    request.isbn(),
                    SearchType.VECTOR,
                    vector,
                    request.warmUp()
            );
            books = bookRepository.vectorSearch(pageable, vectorRequest);
        } else {
            books = bookRepository.search(pageable, request);
        }

        return new BookSearchResult(books);
    }
}
