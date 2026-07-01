package com.nhnacademy.library.external.telegram.gateway;

import com.nhnacademy.library.core.assistant.dto.AssistantBookAnswer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * /assistant/ask API를 HTTP로 호출하는 AI 도서관 비서 Gateway입니다.
 */
@Slf4j
@Component
public class HttpAiLibraryAssistantGateway implements AiLibraryAssistantGateway {

    private final RestClient restClient;

    public HttpAiLibraryAssistantGateway(
            RestClient.Builder restClientBuilder,
            @Value("${telegram.assistant.base-url:http://localhost:8080}")
            String baseUrl
    ) {
        this.restClient = restClientBuilder
                .baseUrl(baseUrl)
                .build();
    }

    @Override
    public List<AssistantBookAnswer> ask(Long chatId, String question) {
        log.debug("[HttpAiLibraryAssistantGateway] 요청 들어옴");
        List<AssistantBookAnswer> answers = restClient.post()
                .uri("/assistant/ask")
                .body(new AskRequest(chatId, question))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
        if (answers == null) {
            return List.of();
        }
        log.debug("[HttpAiLibraryAssistantGateway] 요청 반환");
        return answers;
    }

    private record AskRequest(Long chatId, String question) {
    }
}
