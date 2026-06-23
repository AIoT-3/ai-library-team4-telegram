package com.nhnacademy.library.front.web.service;

import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.dto.BookRecommendationDetails;
import com.nhnacademy.library.core.book.service.rag.BookRecommendationAssembler;
import com.nhnacademy.library.front.web.dto.BookRagRecommendationView;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * AI 추천 결과의 도서 ID를 실제 도서 정보와 결합하여 화면 모델을 생성합니다.
 *
 * 추천 도서를 한 번의 DB 조회로 가져오고 AI가 반환한 추천 순서를 유지합니다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookRagViewService {

    private final BookRecommendationAssembler recommendationAssembler;

    public List<BookRagRecommendationView> createViews(
            List<BookAiRecommendationResponse> recommendations
    ) {
        return recommendationAssembler.assemble(recommendations)
                .stream()
                .map(this::toView)
                .toList();
    }

    private BookRagRecommendationView toView(BookRecommendationDetails details) {
        return new BookRagRecommendationView(
                details.id(),
                details.title(),
                details.authorName(),
                details.publisherName(),
                details.imageUrl(),
                details.relevance(),
                details.why()
        );
    }
}
