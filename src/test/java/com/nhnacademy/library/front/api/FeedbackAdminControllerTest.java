package com.nhnacademy.library.front.api;

import com.nhnacademy.library.core.feedback.domain.FeedbackType;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackResponse;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackStats;
import com.nhnacademy.library.core.feedback.service.FeedbackService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FeedbackAdminController.class)
class FeedbackAdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FeedbackService feedbackService;

    @Test
    void returnsBookFeedbackStats() throws Exception {
        when(feedbackService.getBookFeedbackStats(10L))
                .thenReturn(FeedbackStats.from(3, 1));

        mockMvc.perform(get("/api/admin/feedback/book/10/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.goodCount").value(3))
                .andExpect(jsonPath("$.badCount").value(1))
                .andExpect(jsonPath("$.feedbackScore").value(0.5));
    }

    @Test
    void returnsQueryFeedbackStats() throws Exception {
        when(feedbackService.getQueryFeedbackStats("스프링"))
                .thenReturn(FeedbackStats.from(4, 1));

        mockMvc.perform(get("/api/admin/feedback/stats")
                        .param("query", "스프링"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(5))
                .andExpect(jsonPath("$.goodRatio").value(0.8));
    }

    @Test
    void returnsUserFeedback() throws Exception {
        OffsetDateTime now = OffsetDateTime.now();
        when(feedbackService.getUserFeedback(100L))
                .thenReturn(List.of(new FeedbackResponse(
                        1L,
                        2L,
                        100L,
                        "스프링",
                        10L,
                        "스프링 입문",
                        FeedbackType.GOOD,
                        now,
                        now
                )));

        mockMvc.perform(get("/api/admin/feedback/user/100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].query").value("스프링"))
                .andExpect(jsonPath("$[0].bookTitle")
                        .value("스프링 입문"))
                .andExpect(jsonPath("$[0].type").value("GOOD"));
    }

    @Test
    void rejectsInvalidRecentDays() throws Exception {
        when(feedbackService.getRecentFeedback(31))
                .thenThrow(new IllegalArgumentException(
                        "조회 기간은 1일에서 30일 사이여야 합니다."
                ));

        mockMvc.perform(get("/api/admin/feedback/recent")
                        .param("days", "31"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("조회 기간은 1일에서 30일 사이여야 합니다."));
    }
}
