package com.nhnacademy.library.front.web;

import com.nhnacademy.library.front.web.dto.BookReviewPageView;
import com.nhnacademy.library.front.web.service.BookReviewViewService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * 도서 리뷰 작성, 목록, 통계 및 AI 요약 화면을 제공합니다.
 */
@Controller
@RequiredArgsConstructor
public class BookReviewController {

    private final BookReviewViewService bookReviewViewService;

    @GetMapping("/books/{bookId}/reviews")
    public String reviews(
            @PathVariable Long bookId,
            @PageableDefault(
                    size = 10,
                    sort = "updatedAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable,
            Model model
    ) {
        BookReviewPageView page =
                bookReviewViewService.getPage(bookId, pageable);

        model.addAttribute("view", page);
        return "review/reviews";
    }
}
