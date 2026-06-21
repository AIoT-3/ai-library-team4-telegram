package com.nhnacademy.library.core.book.service.ai;

import com.nhnacademy.library.core.exception.AiServiceException;
import com.nhnacademy.library.core.book.util.TokenEstimator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/**
 * 구성된 ChatModel을 호출하여 RAG 프롬프트에 대한 도서 추천 응답을 생성합니다.
 *
 * AI 호출 시간과 프롬프트의 추정 입력 토큰 수를 기록하고, 빈 응답이나 호출 실패를
 * 애플리케이션 예외로 변환합니다.
 */
@Service
@Slf4j
public class BookAiService {

    private final ChatModel chatModel;

    public BookAiService(
            @Qualifier("ollamaChatModel") ChatModel chatModel
    ) {
        this.chatModel = chatModel;
    }

    /**
     * AI에게 질문하고 답변 받기
     *
     * @param prompt AI에 전달할 프롬프트
     * @return AI 원본 응답
     */
    public String askAboutBooks(String prompt) {
        if (!StringUtils.hasText(prompt)) {
            throw new IllegalArgumentException("프롬프트는 비어 있을 수 없습니다.");
        }

        long startedAt = System.nanoTime();
        log.info(
                "AI 호출 시작: promptLength={}, estimatedInputTokens={}",
                prompt.length(),
                TokenEstimator.estimate(prompt)
        );
        try {
            String response = chatModel.call(prompt);

            if (!StringUtils.hasText(response)) {
                throw new AiServiceException("AI가 빈 응답을 반환했습니다.");
            }

            long elapsedMillis =
                    (System.nanoTime() - startedAt) / 1_000_000;
            log.info(
                    "AI 호출 완료: elapsed={}ms, responseLength={}",
                    elapsedMillis,
                    response.length()
            );
            return response;
        } catch (AiServiceException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new AiServiceException(
                    "AI 도서 추천 서비스 호출에 실패했습니다.",
                    exception
            );
        }
    }
}
