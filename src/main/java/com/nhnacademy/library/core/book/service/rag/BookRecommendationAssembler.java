package com.nhnacademy.library.core.book.service.rag;

import com.nhnacademy.library.core.book.domain.Book;
import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.dto.BookRecommendationDetails;
import com.nhnacademy.library.core.book.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * AI 추천 결과의 도서 ID를 실제 도서 정보와 결합합니다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookRecommendationAssembler {

    private final BookRepository bookRepository;

    /**
     * AI가 반환한 도서 ID 목록을 실제 도서 정보와 결합해 Telegram 출력 DTO로 만든다.
     */
    public List<BookRecommendationDetails> assemble(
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
                        toDetails(
                                recommendation,
                                booksById.get(recommendation.id())
                        )
                )
                .toList();
    }

    /**
     * 추천 사유와 실제 도서 메타데이터를 하나의 표시용 객체로 합친다.
     */
    private BookRecommendationDetails toDetails(
            BookAiRecommendationResponse recommendation,
            Book book
    ) {
        if (book == null) {
            return new BookRecommendationDetails(
                    recommendation.id(),
                    "도서 정보 없음",
                    null,
                    null,
                    null,
                    recommendation.relevance(),
                    recommendation.why()
            );
        }

        return new BookRecommendationDetails(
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
