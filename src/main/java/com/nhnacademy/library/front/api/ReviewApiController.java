package com.nhnacademy.library.front.api;

import com.nhnacademy.library.core.review.dto.ReviewCreateRequest;
import com.nhnacademy.library.core.review.dto.ReviewCreatedResponse;
import com.nhnacademy.library.core.review.dto.ReviewPageResponse;
import com.nhnacademy.library.core.review.dto.ReviewSummaryResponse;
import com.nhnacademy.library.core.review.service.ReviewQueryService;
import com.nhnacademy.library.core.review.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

/**
 * 리뷰 생성, 목록 조회, 통계 및 AI 요약 조회를 제공하는 JSON API입니다.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ReviewApiController {

    private final ReviewService reviewService;
    private final ReviewQueryService reviewQueryService;

    @PostMapping("/reviews")
    public ResponseEntity<ReviewCreatedResponse> createReview(
            @Valid @RequestBody ReviewCreateRequest request
    ) {
        Long reviewId = reviewService.createReview(request);

        return ResponseEntity
                .created(URI.create("/api/reviews/" + reviewId))
                .body(new ReviewCreatedResponse(reviewId));
    }

    @GetMapping("/books/{bookId}/reviews")
    public ReviewPageResponse getReviews(
            @PathVariable Long bookId,
            @PageableDefault(
                    size = 10,
                    sort = "updatedAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable
    ) {
        return reviewQueryService.getReviews(bookId, pageable);
    }

    @GetMapping("/books/{bookId}/review-summary")
    public ReviewSummaryResponse getReviewSummary(
            @PathVariable Long bookId
    ) {
        return reviewQueryService.getSummary(bookId);
    }
}
