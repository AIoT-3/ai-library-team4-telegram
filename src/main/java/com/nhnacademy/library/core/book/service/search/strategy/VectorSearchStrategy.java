package com.nhnacademy.library.core.book.service.search.strategy;

import com.nhnacademy.library.core.book.domain.SearchType;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.book.repository.BookRepository;
import com.nhnacademy.library.core.book.service.embedding.EmbeddingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class VectorSearchStrategy implements SearchStrategy {

    private final BookRepository bookRepository;
    private final EmbeddingService embeddingService;

    @Override
    public SearchType supports() {
        return SearchType.VECTOR;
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
        float[] vector = request.vector() != null
                ? request.vector()
                : embeddingService.getEmbedding(keyword);

        BookSearchRequest vectorRequest = new BookSearchRequest(
                keyword,
                request.isbn(),
                SearchType.VECTOR,
                vector,
                request.warmUp()
        );

        return bookRepository.vectorSearch(pageable, vectorRequest);
    }
}
