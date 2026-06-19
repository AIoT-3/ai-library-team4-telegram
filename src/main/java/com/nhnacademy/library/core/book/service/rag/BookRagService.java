package com.nhnacademy.library.core.book.service.rag;

import com.nhnacademy.library.core.book.domain.SearchType;
import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.book.dto.BookSearchRequest;
import com.nhnacademy.library.core.book.dto.BookSearchResponse;
import com.nhnacademy.library.core.book.dto.BookSearchResult;
import com.nhnacademy.library.core.book.service.ai.BookAiService;
import com.nhnacademy.library.core.book.service.search.BookSearchService;
import com.nhnacademy.library.core.book.util.JsonParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookRagService {

    private static final int RETRIEVAL_CANDIDATE_SIZE = 10;
    private static final int MAX_RECOMMENDATIONS = 5;
    private static final int CONTEXT_CONTENT_LIMIT = 300;

    private final BookSearchService bookSearchService;
    private final BookAiService bookAiService;

    public List<BookAiRecommendationResponse> recommendBooks(String question) {
        if (!StringUtils.hasText(question)) {
            throw new IllegalArgumentException("질문은 비어 있을 수 없습니다.");
        }

        BookSearchRequest request = new BookSearchRequest(
                question,
                null,
                SearchType.HYBRID,
                null,
                false
        );

        BookSearchResult searchResult = bookSearchService.searchBooks(
                PageRequest.of(0, RETRIEVAL_CANDIDATE_SIZE),
                request
        );
        List<BookSearchResponse> books = searchResult.books().getContent();

        log.info("검색된 도서 수 : {}", books.size());

        if (books.isEmpty()) {
            return List.of();
        }

        String context = buildContext(books);
        String prompt = PromptTemplate.createJsonPrompt(question, context);
        String rawResponse = bookAiService.askAboutBooks(prompt);

        List<BookAiRecommendationResponse> recommendations =
                JsonParser.parseRecommendations(rawResponse);

        Set<Long> retrievedBookIds = books.stream()
                .map(BookSearchResponse::getId)
                .collect(Collectors.toSet());

        return recommendations.stream()
                .filter(recommendation ->
                        retrievedBookIds.contains(recommendation.id()))
                .limit(MAX_RECOMMENDATIONS)
                .toList();
    }

    /**
     * 검색 결과를 컨텍스트로 변환
     */
    private String buildContext(List<BookSearchResponse> books) {
        StringBuilder sb = new StringBuilder();

        sb.append("## 도서 정보\n\n");

        for (int i = 0; i < books.size(); i++) {
            BookSearchResponse book = books.get(i);

            sb.append("### 도서 ").append(i + 1).append("\n");
            sb.append("- ID: ").append(book.getId()).append("\n");
            sb.append("- 제목: ").append(valueOrUnknown(book.getTitle())).append("\n");
            sb.append("- 저자: ").append(valueOrUnknown(book.getAuthorName())).append("\n");
            sb.append("- 출판사: ").append(valueOrUnknown(book.getPublisherName())).append("\n");

            if (StringUtils.hasText(book.getBookContent())) {
                String content = book.getBookContent().trim();
                if (content.length() > CONTEXT_CONTENT_LIMIT) {
                    content = content.substring(0, CONTEXT_CONTENT_LIMIT) + "...";
                }
                sb.append("- 내용: ").append(content).append("\n");
            }

            if (book.getSimilarity() != null) {
                sb.append("- 벡터 유사도: ")
                        .append(String.format(
                                Locale.ROOT,
                                "%.1f%%",
                                book.getSimilarity() * 100
                        ))
                        .append("\n");
            }

            if (book.getRrfScore() != null) {
                sb.append("- 하이브리드 종합 점수: ")
                        .append(String.format(
                                Locale.ROOT,
                                "%.4f",
                                book.getRrfScore()
                        ))
                        .append("\n");
            }

            sb.append("\n");
        }

        return sb.toString();
    }

    private String valueOrUnknown(String value) {
        return StringUtils.hasText(value) ? value : "정보 없음";
    }
}
