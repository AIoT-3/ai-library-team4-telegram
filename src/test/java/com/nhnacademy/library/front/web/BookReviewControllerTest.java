package com.nhnacademy.library.front.web;

import com.nhnacademy.library.core.review.dto.ReviewPageResponse;
import com.nhnacademy.library.core.review.dto.ReviewResponse;
import com.nhnacademy.library.core.review.dto.ReviewSummaryResponse;
import com.nhnacademy.library.front.web.dto.BookReviewPageView;
import com.nhnacademy.library.front.web.service.BookReviewViewService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(BookReviewController.class)
class BookReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookReviewViewService bookReviewViewService;

    @Test
    void rendersReviewPage() throws Exception {
        OffsetDateTime now =
                OffsetDateTime.parse("2026-06-22T14:00:00+09:00");
        BookReviewPageView pageView = new BookReviewPageView(
                10L,
                "9781234567890",
                "테스트 도서",
                "테스트 저자",
                "테스트 출판사",
                null,
                new ReviewPageResponse(
                        List.of(new ReviewResponse(
                                1L,
                                10L,
                                "member-1",
                                5L,
                                "설명이 쉽습니다.",
                                now,
                                now
                        )),
                        0,
                        10,
                        1L,
                        1,
                        true,
                        true
                ),
                new ReviewSummaryResponse(
                        10L,
                        1L,
                        new BigDecimal("5.00"),
                        0L,
                        0L,
                        0L,
                        0L,
                        1L,
                        null,
                        true,
                        false,
                        now,
                        null
                )
        );
        when(bookReviewViewService.getPage(
                eq(10L),
                any(Pageable.class)
        )).thenReturn(pageView);

        mockMvc.perform(get("/books/10/reviews"))
                .andExpect(status().isOk())
                .andExpect(view().name("review/reviews"))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("테스트 도서")
                ))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("설명이 쉽습니다.")
                ))
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("리뷰 등록")
                ));
    }
}
