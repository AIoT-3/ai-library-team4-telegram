package com.nhnacademy.library.front.web;

import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.service.rag.BookRagService;
import com.nhnacademy.library.front.web.dto.BookRagRecommendationView;
import com.nhnacademy.library.front.web.service.BookRagViewService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * RAG 도서 추천 컨트롤러
 */
@Controller
@RequiredArgsConstructor
public class BookRagController {

    private final BookRagService bookRagService;
    private final BookRagViewService bookRagViewService;

    /**
     * AI 도서 추천
     */
    @GetMapping("/rag/recommend")
    public String recommendBooks(
            @RequestParam String question,
            Model model
    ) {
        List<BookAiRecommendationResponse> recommendations =
                bookRagService.recommendBooks(question);
        List<BookRagRecommendationView> recommendationViews =
                bookRagViewService.createViews(recommendations);

        model.addAttribute("recommendations", recommendationViews);
        model.addAttribute("question", question);

        return "rag/result";
    }
}
