package com.nhnacademy.library.core.book.service.embedding;

import com.nhnacademy.library.core.book.repository.BookEmbeddingJdbcRepository;
import com.nhnacademy.library.core.book.repository.BookEmbeddingJdbcRepository.EmbeddingUpdate;
import com.nhnacademy.library.core.book.repository.BookEmbeddingJdbcRepository.PendingBook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookEmbeddingServiceTest {

    @Mock
    private EmbeddingService embeddingService;

    @Mock
    private BookEmbeddingJdbcRepository bookEmbeddingJdbcRepository;

    private BookEmbeddingService bookEmbeddingService;

    @BeforeEach
    void setUp() {
        bookEmbeddingService = new BookEmbeddingService(
                bookEmbeddingJdbcRepository,
                embeddingService,
                1,
                32
        );
    }

    @Test
    void generatesAndAssignsEmbeddingsInBookOrder() {
        PendingBook firstTarget = new PendingBook(
                1L,
                "자바 입문",
                "홍길동",
                "자바 기초"
        );

        PendingBook secondTarget = new PendingBook(
                2L,
                "스프링 입문",
                "김개발",
                "스프링 기초"
        );

        List<PendingBook> targets = List.of(firstTarget, secondTarget);

        when(bookEmbeddingJdbcRepository.findPendingAfter(Long.MIN_VALUE, 32))
                .thenReturn(targets);

        float[] firstEmbedding = {0.1f, 0.2f};
        float[] secondEmbedding = {0.3f, 0.4f};

        List<float[]> embeddings = List.of(firstEmbedding, secondEmbedding);

        when(embeddingService.getEmbedding(any(List.class)))
                .thenReturn(embeddings);

        int generatedCount = bookEmbeddingService.generateEmbeddings();

        assertThat(generatedCount).isEqualTo(2);

        verify(bookEmbeddingJdbcRepository).findPendingAfter(Long.MIN_VALUE, 32);
        verify(embeddingService).getEmbedding(any(List.class));
        verify(bookEmbeddingJdbcRepository).batchUpdateEmbeddings(anyList());
    }

    @Test
    void doesNotCallEmbeddingApiWhenNoBooksRemain() {
        when(bookEmbeddingJdbcRepository.findPendingAfter(Long.MIN_VALUE, 32))
                .thenReturn(List.of());

        int generatedCount = bookEmbeddingService.generateEmbeddings();

        assertThat(generatedCount).isZero();

        verify(bookEmbeddingJdbcRepository).findPendingAfter(Long.MIN_VALUE, 32);
        verify(embeddingService, never()).getEmbedding(any(List.class));
        verify(bookEmbeddingJdbcRepository, never())
                .batchUpdateEmbeddings(anyList());
    }
}
