package com.nhnacademy.library.front.api;

import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackRecordedResponse;
import com.nhnacademy.library.core.feedback.dto.feedback.FeedbackRequest;
import com.nhnacademy.library.core.feedback.dto.search.SearchSessionCreateRequest;
import com.nhnacademy.library.core.feedback.dto.search.SearchSessionCreatedResponse;
import com.nhnacademy.library.core.feedback.service.FeedbackService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/**
 * 검색 세션 생성과 도서 피드백 저장 JSON API입니다.
 */
@RestController
@RequestMapping("/api/feedback")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;

    @PostMapping("/sessions")
    public ResponseEntity<SearchSessionCreatedResponse> createSearchSession(
            @Valid @RequestBody SearchSessionCreateRequest request
    ) {
        Long searchSessionId = feedbackService.createSearchSession(
                request.userId(),
                request.query()
        );

        return ResponseEntity
                .created(URI.create(
                        "/api/feedback/sessions/" + searchSessionId
                ))
                .body(new SearchSessionCreatedResponse(searchSessionId));
    }

    @PostMapping
    public ResponseEntity<FeedbackRecordedResponse> recordFeedback(
            @Valid
            @RequestBody FeedbackRequest request
    ) {
        Long feedbackId = feedbackService.recordFeedback(request);

        return ResponseEntity
                .created(URI.create("/api/feedback/" + feedbackId))
                .body(new FeedbackRecordedResponse(feedbackId));
    }
}
