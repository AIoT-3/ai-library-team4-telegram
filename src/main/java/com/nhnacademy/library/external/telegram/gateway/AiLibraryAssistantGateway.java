package com.nhnacademy.library.external.telegram.gateway;

import com.nhnacademy.library.core.assistant.dto.AssistantBookAnswer;

import java.util.List;

/**
 * Telegram 어댑터가 AI 도서관 비서 API를 호출하기 위한 포트입니다.
 */
public interface AiLibraryAssistantGateway {

    /**
     * 사용자 자연어 질문을 AI 도서관 비서에 전달하고 도서별 답변을 받는다.
     */
    List<AssistantBookAnswer> ask(Long chatId, String question);
}
