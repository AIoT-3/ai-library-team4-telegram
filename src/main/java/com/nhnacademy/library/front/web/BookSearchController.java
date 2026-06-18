package com.nhnacademy.library.front.web;

import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResult;
import com.nhnacademy.library.core.book.service.search.BookSearchService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.List;
import java.util.stream.IntStream;

@Controller
@RequiredArgsConstructor
public class BookSearchController {
    private final BookSearchService bookSearchService;

    @GetMapping("/")
    public String index(
            @ModelAttribute BookSearchRequest request,
            @PageableDefault(size = 24) Pageable pageable,
            Model model
    ) {
        long startedAt = System.nanoTime();
        BookSearchResult result = bookSearchService.searchBooks(pageable, request);
        double searchTimeSeconds = (System.nanoTime() - startedAt) / 1_000_000_000.0;

        model.addAttribute("books", result.books().getContent());
        model.addAttribute("page", result.books());
        model.addAttribute("request", request);
        model.addAttribute("searchTime", String.format("%.3f", searchTimeSeconds));
        model.addAttribute("pageNumbers", createPageNumbers(
                result.books().getNumber(),
                result.books().getTotalPages()
        ));

        return "index/index";
    }

    private List<Integer> createPageNumbers(int currentPage, int totalPages) {
        if (totalPages == 0) {
            return List.of();
        }

        int startPage = Math.max(0, currentPage - 2);
        int endPage = Math.min(totalPages - 1, currentPage + 2);

        return IntStream.rangeClosed(startPage, endPage)
                .boxed()
                .toList();
    }
}
