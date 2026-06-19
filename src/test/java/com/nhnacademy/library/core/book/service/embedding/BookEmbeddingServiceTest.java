package com.nhnacademy.library.core.book.service.embedding;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.repository.BookRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookEmbeddingServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private EmbeddingService embeddingService;

    @Mock
    private Book firstBook;

    @Mock
    private Book secondBook;

    @InjectMocks
    private BookEmbeddingService bookEmbeddingService;

    @Test
    void generatesAndAssignsEmbeddingsInBookOrder() {
        when(firstBook.getTitle()).thenReturn("자바 입문");
        when(firstBook.getAuthorName()).thenReturn("홍길동");
        when(firstBook.getBookContent()).thenReturn("자바 기초");
        when(secondBook.getTitle()).thenReturn("스프링 입문");
        when(secondBook.getAuthorName()).thenReturn("김개발");
        when(secondBook.getBookContent()).thenReturn("스프링 기초");
        when(bookRepository
                .findAllByTitleIsNotNullAndBookContentIsNotNullAndEmbeddingIsNull(any(Pageable.class)))
                .thenReturn(List.of(firstBook, secondBook));

        float[] firstEmbedding = {0.1f, 0.2f};
        float[] secondEmbedding = {0.3f, 0.4f};
        when(embeddingService.getEmbedding(any(List.class)))
                .thenReturn(List.of(firstEmbedding, secondEmbedding));

        int generatedCount = bookEmbeddingService.generateEmbeddings();

        assertThat(generatedCount).isEqualTo(2);
        verify(firstBook).updateEmbedding(firstEmbedding);
        verify(secondBook).updateEmbedding(secondEmbedding);
    }

    @Test
    void doesNotCallEmbeddingApiWhenNoBooksRemain() {
        when(bookRepository
                .findAllByTitleIsNotNullAndBookContentIsNotNullAndEmbeddingIsNull(any(Pageable.class)))
                .thenReturn(List.of());

        int generatedCount = bookEmbeddingService.generateEmbeddings();

        assertThat(generatedCount).isZero();
        verify(embeddingService, never()).getEmbedding(any(List.class));
    }
}
