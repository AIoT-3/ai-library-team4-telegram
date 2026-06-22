package com.nhnacademy.library.batch.init.event;

import com.nhnacademy.library.core.book.service.rag.BookRagService;
import com.nhnacademy.library.core.config.PopularQueries;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BookSearchEventListenerTest {

    @Test
    void warmsUpEveryPopularQueryThroughRagService() {
        BookRagService bookRagService = mock(BookRagService.class);
        when(bookRagService.recommendBooks(
                org.mockito.ArgumentMatchers.anyString()
        )).thenReturn(List.of());
        BookSearchEventListener listener =
                new BookSearchEventListener(bookRagService);

        listener.warmUpCache();

        for (PopularQueries popularQuery : PopularQueries.values()) {
            verify(bookRagService).recommendBooks(popularQuery.getQuery());
        }
        verify(bookRagService, times(PopularQueries.values().length))
                .recommendBooks(
                        org.mockito.ArgumentMatchers.anyString()
                );
    }
}
