package com.nhnacademy.library.core.book.service.search.strategy;

import com.nhnacademy.library.core.book.domain.SearchType;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.repository.BookRepository;
import com.nhnacademy.library.core.book.service.embedding.EmbeddingService;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class VectorSearchStrategyTest {

    @Test
    void reusesVectorFromRequest() {
        BookRepository bookRepository = mock(BookRepository.class);
        EmbeddingService embeddingService = mock(EmbeddingService.class);
        VectorSearchStrategy strategy = new VectorSearchStrategy(
                bookRepository,
                embeddingService
        );
        var pageable = PageRequest.of(0, 10);
        float[] vector = new float[]{1.0f, 2.0f};
        BookSearchRequest request = new BookSearchRequest(
                "자바",
                null,
                SearchType.VECTOR,
                vector,
                false
        );
        when(bookRepository.vectorSearch(
                org.mockito.ArgumentMatchers.eq(pageable),
                org.mockito.ArgumentMatchers.any()
        )).thenReturn(Page.empty(pageable));

        strategy.search(pageable, request);

        verify(embeddingService, never()).getEmbedding("자바");
        verify(bookRepository).vectorSearch(
                org.mockito.ArgumentMatchers.eq(pageable),
                argThat(vectorRequest -> vectorRequest.vector() == vector)
        );
    }
}
