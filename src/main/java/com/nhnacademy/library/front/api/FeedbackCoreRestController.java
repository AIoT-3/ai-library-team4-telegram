package com.nhnacademy.library.front.api;

import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackLikedBooksResponse;
import com.nhnacademy.library.core.feedback.service.FeedbackService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping
@RequiredArgsConstructor
public class FeedbackCoreRestController {
    private final FeedbackService feedbackService;

    @GetMapping("/api/telegram/feedback/{chat-id}/liked-books")
    public ResponseEntity<FeedbackLikedBooksResponse> getRecentLikedBooks(@PathVariable("chat-id")Long chatId){
        return ResponseEntity.ok().body(feedbackService.getRecentLikedBooks(chatId));
    }
}
