package com.nhnacademy.library.front.api;

import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackResponse;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackStats;
import com.nhnacademy.library.core.feedback.service.FeedbackService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 수집된 검색 피드백의 통계와 내역을 조회하는 관리자 API입니다.
 */
@RestController
@RequestMapping("/api/admin/feedback")
@RequiredArgsConstructor
public class FeedbackAdminController {

    private final FeedbackService feedbackService;

    @GetMapping("/book/{bookId}/stats")
    public FeedbackStats getBookStats(@PathVariable Long bookId) {
        return feedbackService.getBookFeedbackStats(bookId);
    }

    @GetMapping("/books/stats")
    public Map<Long, FeedbackStats> getBooksStats(@RequestParam List<Long> bookIds) {
        return feedbackService.getBookFeedbackStats(bookIds);
    }

    @GetMapping("/stats")
    public FeedbackStats getQueryStats(@RequestParam String query) {
        return feedbackService.getQueryFeedbackStats(query);
    }

    @GetMapping("/recent")
    public List<FeedbackResponse> getRecentFeedback(
            @RequestParam(defaultValue = "7") int days
    ) {
        return feedbackService.getRecentFeedback(days);
    }

    @GetMapping("/user/{userId}")
    public List<FeedbackResponse> getUserFeedback(
            @PathVariable Long userId
    ) {
        return feedbackService.getUserFeedback(userId);
    }
}
