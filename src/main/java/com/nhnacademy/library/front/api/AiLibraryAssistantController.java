package com.nhnacademy.library.front.api;

import com.nhnacademy.library.core.assistant.dto.AssistantBookAnswer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.List;

/**
 * AI 도서관 비서 에이전트 호출을 위한 테스트 컨트롤러입니다.
 */
@RestController
@RequestMapping("/assistant")
@RequiredArgsConstructor
@Slf4j
@ConditionalOnBean(name = "aiLibraryAssistantAgent")
public class AiLibraryAssistantController {

    @Qualifier("aiLibraryAssistantAgent")
    private final Object aiLibraryAssistantAgent;

    /**
     * 사용자의 자연어 질문을 접수하여 AI 에이전트를 통해 처리한 후 답변을 반환합니다.
     */
    @PostMapping("/ask")
    public ResponseEntity<List<AssistantBookAnswer>> ask(
            @RequestBody AskRequest request
    ) {
        log.info(
                "[AiLibraryAssistantController] AI 비서 질문 접수: {}",
                request.message()
        );
        return ResponseEntity.ok(askAgent(request.message()));
    }

    public record AskRequest(String message) {
    }

    @SuppressWarnings("unchecked")
    private List<AssistantBookAnswer> askAgent(String message) {
        try {
            Method ask = aiLibraryAssistantAgent
                    .getClass()
                    .getMethod("ask", String.class);
            return (List<AssistantBookAnswer>) ask.invoke(
                    aiLibraryAssistantAgent,
                    message
            );
        } catch (NoSuchMethodException exception) {
            throw new IllegalStateException(
                    "aiLibraryAssistantAgent bean에 ask(String) 메서드가 없습니다.",
                    exception
            );
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException(
                    "aiLibraryAssistantAgent.ask(String)에 접근할 수 없습니다.",
                    exception
            );
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            throw new IllegalStateException(
                    "aiLibraryAssistantAgent.ask(String) 호출 중 오류가 발생했습니다.",
                    cause
            );
        }
    }
}
