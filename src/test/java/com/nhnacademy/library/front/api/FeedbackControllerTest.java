package com.nhnacademy.library.front.api;

import com.nhnacademy.library.core.feedback.service.FeedbackService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FeedbackController.class)
class FeedbackControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FeedbackService feedbackService;

    @Test
    void createsSearchSession() throws Exception {
        when(feedbackService.createSearchSession(eq(100L), eq("스프링")))
                .thenReturn(12L);

        mockMvc.perform(post("/api/feedback/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": 100,
                                  "query": "스프링"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "/api/feedback/sessions/12"
                ))
                .andExpect(jsonPath("$.searchSessionId").value(12));
    }

    @Test
    void recordsFeedback() throws Exception {
        when(feedbackService.recordFeedback(any())).thenReturn(30L);

        mockMvc.perform(post("/api/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": 100,
                                  "searchSessionId": 12,
                                  "bookId": 305,
                                  "type": "GOOD"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string(
                        "Location",
                        "/api/feedback/30"
                ))
                .andExpect(jsonPath("$.feedbackId").value(30));
    }

    @Test
    void rejectsInvalidSearchSessionRequestAsJson() throws Exception {
        mockMvc.perform(post("/api/feedback/sessions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": null,
                                  "query": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("요청 값이 올바르지 않습니다."))
                .andExpect(jsonPath("$.fieldErrors.userId").exists())
                .andExpect(jsonPath("$.fieldErrors.query").exists());
    }

    @Test
    void rejectsInvalidFeedbackRequestAsJson() throws Exception {
        mockMvc.perform(post("/api/feedback")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": null,
                                  "searchSessionId": 0,
                                  "bookId": 0,
                                  "type": null
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("요청 값이 올바르지 않습니다."))
                .andExpect(jsonPath("$.fieldErrors.userId").exists())
                .andExpect(jsonPath("$.fieldErrors.searchSessionId").exists())
                .andExpect(jsonPath("$.fieldErrors.bookId").exists())
                .andExpect(jsonPath("$.fieldErrors.type").exists());
    }
}
