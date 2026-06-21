package com.nhnacademy.library.core.book.util;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nhnacademy.library.core.book.dto.BookAiRecommendationResponse;
import com.nhnacademy.library.core.exception.AiResponseParseException;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * AI가 반환한 JSON 응답을 추천 DTO 목록으로 변환한다.
 */
public final class JsonParser {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private static final TypeReference<List<BookAiRecommendationResponse>>
            RECOMMENDATION_LIST_TYPE = new TypeReference<>() {
            };

    private JsonParser() {
    }

    /**
     *  AI 응답을 DTO 리스트로 변환
     *
     * @param rawResponse AI 원본 응답
     * @return relevance 내림차순 추천 목록
     */
    public static List<BookAiRecommendationResponse> parseRecommendations(
            String rawResponse
    ) {
        return parse(rawResponse, null);
    }

    /**
     * AI 응답을 파싱하고 입력 컨텍스트에 포함된 도서 ID만 허용합니다.
     *
     * @param rawResponse AI 원본 응답
     * @param allowedBookIds 추천에 사용할 수 있는 도서 ID
     * @return 유효한 도서만 남긴 추천 목록
     */
    public static List<BookAiRecommendationResponse> parseRecommendations(
            String rawResponse,
            Set<Long> allowedBookIds
    ) {
        if (allowedBookIds == null) {
            throw new IllegalArgumentException(
                    "허용 도서 ID 목록은 null일 수 없습니다."
            );
        }
        return parse(rawResponse, Set.copyOf(allowedBookIds));
    }

    private static List<BookAiRecommendationResponse> parse(
            String rawResponse,
            Set<Long> allowedBookIds
    ) {
        if (!StringUtils.hasText(rawResponse)) {
            throw new AiResponseParseException("AI 응답이 비어 있습니다.");
        }

        try {
            String jsonPart = extractJson(rawResponse);
            List<BookAiRecommendationResponse> recommendations =
                    OBJECT_MAPPER.readValue(jsonPart, RECOMMENDATION_LIST_TYPE);

            return validateAndNormalize(
                    recommendations,
                    allowedBookIds
            );
        } catch (AiResponseParseException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new AiResponseParseException(
                    "AI 응답을 추천 결과로 변환할 수 없습니다.",
                    exception
            );
        }
    }

    /**
     * 응답에서 JSON 부분만 추출
     *
     * AI가 ```json ... ``` 형식으로 응답할 수 있음
     */
    private static String extractJson(String response) {
        String cleaned = response
                .replaceFirst("(?i)^\\s*```json\\s*", "")
                .replaceFirst("^\\s*```\\s*", "")
                .replaceFirst("\\s*```\\s*$", "")
                .trim();

        int arrayStart = cleaned.indexOf('[');
        int arrayEnd = cleaned.lastIndexOf(']');

        if (arrayStart < 0 || arrayEnd < arrayStart) {
            throw new AiResponseParseException(
                    "AI 응답에서 JSON 배열을 찾을 수 없습니다."
            );
        }

        return cleaned.substring(arrayStart, arrayEnd + 1);
    }

    private static List<BookAiRecommendationResponse> validateAndNormalize(
            List<BookAiRecommendationResponse> recommendations,
            Set<Long> allowedBookIds
    ) {
        if (recommendations == null) {
            throw new AiResponseParseException("추천 결과가 null입니다.");
        }

        List<BookAiRecommendationResponse> validRecommendations =
                allowedBookIds == null
                        ? recommendations
                        : recommendations.stream()
                                .filter(recommendation ->
                                        recommendation != null
                                                && recommendation.id() > 0
                                                && allowedBookIds.contains(
                                                        recommendation.id()
                                                )
                                )
                                .toList();

        validRecommendations.forEach(JsonParser::validate);

        return validRecommendations.stream()
                .collect(Collectors.toMap(
                        BookAiRecommendationResponse::id,
                        Function.identity(),
                        JsonParser::selectHigherRelevance
                ))
                .values()
                .stream()
                .sorted(Comparator
                        .comparingInt(BookAiRecommendationResponse::relevance)
                        .reversed()
                        .thenComparingLong(BookAiRecommendationResponse::id))
                .toList();
    }

    private static void validate(BookAiRecommendationResponse recommendation) {
        if (recommendation == null) {
            throw new AiResponseParseException(
                    "추천 결과에 null 항목이 포함되어 있습니다."
            );
        }
        if (recommendation.id() <= 0) {
            throw new AiResponseParseException("도서 ID는 양수여야 합니다.");
        }
        if (recommendation.relevance() < 0
                || recommendation.relevance() > 100) {
            throw new AiResponseParseException(
                    "연관성 점수는 0에서 100 사이여야 합니다."
            );
        }
        if (!StringUtils.hasText(recommendation.why())) {
            throw new AiResponseParseException("추천 사유가 비어 있습니다.");
        }
    }

    private static BookAiRecommendationResponse selectHigherRelevance(
            BookAiRecommendationResponse first,
            BookAiRecommendationResponse second
    ) {
        return first.relevance() >= second.relevance() ? first : second;
    }
}
