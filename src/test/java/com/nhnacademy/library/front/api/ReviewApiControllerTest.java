package com.nhnacademy.library.front.api;

import com.nhnacademy.library.core.review.dto.ReviewPageResponse;
import com.nhnacademy.library.core.review.dto.ReviewResponse;
import com.nhnacademy.library.core.review.dto.ReviewSummaryResponse;
import com.nhnacademy.library.core.review.service.ReviewQueryService;
import com.nhnacademy.library.core.review.service.ReviewService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReviewApiController.class)
class ReviewApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReviewService reviewService;

    @MockitoBean
    private ReviewQueryService reviewQueryService;

    @Test
    void createsReview() throws Exception {
        when(reviewService.createReview(any())).thenReturn(25L);

        mockMvc.perform(post("/api/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bookId": 10,
                                  "reviewerId": "member-1",
                                  "rating": 5,
                                  "content": "설명이 이해하기 쉽습니다."
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "/api/reviews/25"
                ))
                .andExpect(jsonPath("$.reviewId").value(25));
    }

    @Test
    void returnsReviewPage() throws Exception {
        OffsetDateTime now =
                OffsetDateTime.parse("2026-06-22T10:00:00+09:00");
        ReviewPageResponse response = new ReviewPageResponse(
                List.of(new ReviewResponse(
                        25L,
                        10L,
                        "member-1",
                        5,
                        "설명이 이해하기 쉽습니다.",
                        now,
                        now
                )),
                0,
                10,
                1,
                1,
                true,
                true
        );
        when(reviewQueryService.getReviews(eq(10L), any()))
                .thenReturn(response);

        mockMvc.perform(get("/api/books/10/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reviews[0].id").value(25))
                .andExpect(jsonPath("$.reviews[0].rating").value(5))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void returnsReviewSummary() throws Exception {
        when(reviewQueryService.getSummary(10L))
                .thenReturn(new ReviewSummaryResponse(
                        10L,
                        2L,
                        new BigDecimal("4.00"),
                        0L,
                        0L,
                        1L,
                        0L,
                        1L,
                        "입문자에게 적합합니다.",
                        false,
                        false,
                        null,
                        null
                ));

        mockMvc.perform(get("/api/books/10/review-summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookId").value(10))
                .andExpect(jsonPath("$.reviewCount").value(2))
                .andExpect(jsonPath("$.averageRating").value(4.00))
                .andExpect(jsonPath("$.reviewSummary")
                        .value("입문자에게 적합합니다."));
    }

    @Test
    void rejectsInvalidReviewRequestAsJson() throws Exception {
        mockMvc.perform(post("/api/reviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "bookId": null,
                                  "reviewerId": "",
                                  "rating": 6,
                                  "content": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("요청 값이 올바르지 않습니다."))
                .andExpect(jsonPath("$.fieldErrors.bookId").exists())
                .andExpect(jsonPath("$.fieldErrors.reviewerId").exists())
                .andExpect(jsonPath("$.fieldErrors.rating").exists())
                .andExpect(jsonPath("$.fieldErrors.content").exists());
    }
}
