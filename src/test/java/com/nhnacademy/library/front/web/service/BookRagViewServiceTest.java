package com.nhnacademy.library.front.web.service;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.repository.BookRepository;
import com.nhnacademy.library.core.book.service.rag.BookRecommendationAssembler;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BookRagViewServiceTest {

    @Test
    void combinesRecommendationsWithBooksAndKeepsRecommendationOrder() {
        BookRepository bookRepository = mock(BookRepository.class);
        Book firstBook = mock(Book.class);
        Book secondBook = mock(Book.class);
        when(firstBook.getId()).thenReturn(1L);
        when(firstBook.getTitle()).thenReturn("첫 번째 책");
        when(secondBook.getId()).thenReturn(2L);
        when(secondBook.getTitle()).thenReturn("두 번째 책");
        when(bookRepository.findAllById(List.of(2L, 1L)))
                .thenReturn(List.of(firstBook, secondBook));
        BookRecommendationAssembler assembler =
                new BookRecommendationAssembler(bookRepository);
        BookRagViewService service =
                new BookRagViewService(assembler);

        var views = service.createViews(List.of(
                new BookAiRecommendationResponse(2L, 95, "첫 추천"),
                new BookAiRecommendationResponse(1L, 90, "두 번째 추천")
        ));

        assertThat(views)
                .extracting(view -> view.id())
                .containsExactly(2L, 1L);
        assertThat(views.get(0).title()).isEqualTo("두 번째 책");
    }
}
