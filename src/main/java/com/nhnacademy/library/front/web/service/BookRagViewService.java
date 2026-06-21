package com.nhnacademy.library.front.web.service;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.repository.BookRepository;
import com.nhnacademy.library.front.web.dto.BookRagRecommendationView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * AI 추천 결과의 도서 ID를 실제 도서 정보와 결합하여 화면 모델을 생성합니다.
 *
 * 추천 도서를 한 번의 DB 조회로 가져오고 AI가 반환한 추천 순서를 유지합니다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookRagViewService {

    private final BookRepository bookRepository;

    public List<BookRagRecommendationView> createViews(
            List<BookAiRecommendationResponse> recommendations
    ) {
        if (recommendations.isEmpty()) {
            return List.of();
        }

        List<Long> bookIds = recommendations.stream()
                .map(BookAiRecommendationResponse::id)
                .toList();
        Map<Long, Book> booksById = bookRepository.findAllById(bookIds)
                .stream()
                .collect(Collectors.toMap(
                        Book::getId,
                        Function.identity()
                ));

        return recommendations.stream()
                .map(recommendation ->
                        toView(recommendation, booksById.get(recommendation.id()))
                )
                .toList();
    }

    private BookRagRecommendationView toView(
            BookAiRecommendationResponse recommendation,
            Book book
    ) {
        if (book == null) {
            return new BookRagRecommendationView(
                    recommendation.id(),
                    "도서 정보 없음",
                    null,
                    null,
                    null,
                    recommendation.relevance(),
                    recommendation.why()
            );
        }

        return new BookRagRecommendationView(
                recommendation.id(),
                book.getTitle(),
                book.getAuthorName(),
                book.getPublisherName(),
                book.getImageUrl(),
                recommendation.relevance(),
                recommendation.why()
        );
    }
}
