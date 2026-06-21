package com.nhnacademy.library.core.book.service.search;

import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RrfFusionServiceTest {

    private final RrfFusionService rrfFusionService =
            new RrfFusionService();

    @Test
    void bookFoundByBothSearchesReceivesCombinedScore() {
        BookSearchResponse keywordFirst = book(1L);
        BookSearchResponse keywordSecond = book(2L);
        BookSearchResponse vectorFirst = book(2L);
        vectorFirst.updateSimilarity(0.95);

        List<BookSearchResponse> result = rrfFusionService.fuse(
                List.of(keywordFirst, keywordSecond),
                List.of(vectorFirst)
        );

        assertThat(result)
                .extracting(BookSearchResponse::getId)
                .containsExactly(2L, 1L);
        assertThat(result.get(0).getSimilarity()).isEqualTo(0.95);
        assertThat(result.get(0).getRrfScore())
                .isGreaterThan(result.get(1).getRrfScore());
    }

    private BookSearchResponse book(long id) {
        return new BookSearchResponse(
                id,
                "isbn-" + id,
                "책 " + id,
                null,
                "저자",
                "출판사",
                BigDecimal.ZERO,
                null,
                null,
                "내용"
        );
    }
}
