package com.nhnacademy.library.core.book.service.embedding;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookEmbeddingServiceTest {

    @Mock
    private EmbeddingService embeddingService;

    @Mock
    private BookEmbeddingTransactionService transactionService;

    @InjectMocks
    private BookEmbeddingService bookEmbeddingService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(bookEmbeddingService, "batchSize", 32);
    }

    @Test
    void generatesAndAssignsEmbeddingsInBookOrder() {
        BookEmbeddingTarget firstTarget = new BookEmbeddingTarget(
                1L,
                "자바 입문",
                "홍길동",
                "자바 기초"
        );

        BookEmbeddingTarget secondTarget = new BookEmbeddingTarget(
                2L,
                "스프링 입문",
                "김개발",
                "스프링 기초"
        );

        List<BookEmbeddingTarget> targets = List.of(firstTarget, secondTarget);

        when(transactionService.findTargets(32))
                .thenReturn(targets);

        float[] firstEmbedding = {0.1f, 0.2f};
        float[] secondEmbedding = {0.3f, 0.4f};

        List<float[]> embeddings = List.of(firstEmbedding, secondEmbedding);

        when(embeddingService.getEmbedding(any(List.class)))
                .thenReturn(embeddings);

        int generatedCount = bookEmbeddingService.generateEmbeddings();

        assertThat(generatedCount).isEqualTo(2);

        verify(transactionService).findTargets(32);
        verify(embeddingService).getEmbedding(any(List.class));
        verify(transactionService).saveEmbeddings(targets, embeddings);
    }

    @Test
    void doesNotCallEmbeddingApiWhenNoBooksRemain() {
        when(transactionService.findTargets(32))
                .thenReturn(List.of());

        int generatedCount = bookEmbeddingService.generateEmbeddings();

        assertThat(generatedCount).isZero();

        verify(transactionService).findTargets(32);
        verify(embeddingService, never()).getEmbedding(any(List.class));
        verify(transactionService, never()).saveEmbeddings(any(List.class), any(List.class));
    }
}